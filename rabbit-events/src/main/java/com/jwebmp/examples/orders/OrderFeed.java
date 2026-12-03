package com.jwebmp.examples.orders;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.websocket.*;
import io.vertx.core.Future;
import io.vertx.rabbitmq.RabbitMQClient;
import io.vertx.rabbitmq.RabbitMQConsumer;
import java.util.ServiceLoader;
import java.util.UUID;

@Singleton
public final class OrderFeed {
    private static final System.Logger LOG = System.getLogger(OrderFeed.class.getName());
    private final String group = "__vertx_orders_" + UUID.randomUUID();
    private final RabbitMQClient client;
    private final IGuicedWebSocket bridge;
    private final GuicedWebSocketOnAddToGroup<?> add;
    private final GuicedWebSocketOnPublish<?> publish;
    private final GuicedWebSocketOnRemoveFromGroup<?> remove;
    private Future<RabbitMQConsumer> subscription;

    @Inject
    public OrderFeed(RabbitMQClient client, IGuicedWebSocket bridge) {
        this.client = client;
        this.bridge = bridge;
        this.add = hook(GuicedWebSocketOnAddToGroup.class);
        this.publish = hook(GuicedWebSocketOnPublish.class);
        this.remove = hook(GuicedWebSocketOnRemoveFromGroup.class);
    }

    private static <T> T hook(Class<T> service) {
        return ServiceLoader.load(service).stream().map(ServiceLoader.Provider::type)
                .filter(type -> type.getPackageName().equals("com.jwebmp.rabbit.implementations"))
                .findFirst().map(IGuiceContext::get).orElseThrow();
    }

    public synchronized Future<RabbitMQConsumer> listen() {
        if (subscription == null || subscription.failed()) {
            subscription = client.start()
                    .onSuccess(ignored -> LOG.log(System.Logger.Level.INFO, "Order broker connected"))
                    .compose(ignored -> Future.fromCompletionStage(add.onAddToGroup(group)))
                    .onSuccess(ok -> LOG.log(System.Logger.Level.INFO, "Order group declared: " + ok))
                    .compose(ok -> ok ? client.queueDeclare(group, false, true, true)
                            : Future.failedFuture("Cannot declare order exchange"))
                    .compose(ignored -> client.queueBind(group, group, ""))
                    .compose(ignored -> client.basicConsumer(group))
                    .onSuccess(consumer -> LOG.log(System.Logger.Level.INFO, "Order consumer ready"))
                    .onSuccess(consumer -> consumer.handler(message ->
                            bridge.broadcastMessage(group, message.body().toString())));
        }
        return subscription;
    }

    public String destination() { return "/toStomp/" + group; }

    public boolean publish(String order) throws Exception { return publish.publish(group, order); }

    public Future<Void> stop() {
        if (!client.isConnected()) return Future.succeededFuture();
        // Delete the temporary exchange while the queue still exists. Its last binding
        // would otherwise auto-delete it as part of consumer cancellation.
        return Future.fromCompletionStage(remove.onRemoveFromGroup(group))
                .compose(ok -> ok ? Future.<Void>succeededFuture() : Future.failedFuture("Exchange cleanup failed"))
                .eventually(client::stop);
    }
}
