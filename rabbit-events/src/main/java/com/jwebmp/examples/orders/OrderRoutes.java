package com.jwebmp.examples.orders;

import com.google.inject.Inject;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.ext.web.Router;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.UUID;

public final class OrderRoutes implements VertxRouterConfigurator<OrderRoutes> {
    private static final System.Logger LOG = System.getLogger(OrderRoutes.class.getName());
    @Inject private OrderFeed feed;
    @Inject private Vertx vertx;

    @Override public Router builder(Router router) {
        Buffer page;
        try (var input = Objects.requireNonNull(OrderRoutes.class.getResourceAsStream("/orders.html"))) {
            page = Buffer.buffer(input.readAllBytes());
        } catch (IOException e) { throw new UncheckedIOException(e); }
        router.get("/orders").handler(ctx -> ctx.response().putHeader("content-type", "text/html; charset=utf-8").end(page));
        router.get("/orders/feed").handler(ctx -> ctx.request().toWebSocket().onSuccess(socket -> {
            var consumer = vertx.eventBus().<String>localConsumer(feed.destination());
            consumer.handler(message -> socket.writeTextMessage(message.body()));
            socket.closeHandler(closed -> consumer.unregister());
            feed.listen().onSuccess(ready -> socket.writeTextMessage("ready")).onFailure(error -> {
                LOG.log(System.Logger.Level.WARNING, "Cannot open broker feed", error);
                socket.close((short) 1011, "Broker unavailable");
            });
        }).onFailure(ctx::fail));
        router.post("/orders/:id").handler(ctx -> {
            String id = ctx.pathParam("id");
            try {
                if (!UUID.fromString(id).toString().equals(id)) throw new IllegalArgumentException();
            } catch (IllegalArgumentException invalid) {
                ctx.response().setStatusCode(400).end();
                return;
            }
            // The synchronous hook waits for broker I/O. Keep the Vert.x context free to complete it.
            var context = Vertx.currentContext();
            Thread.startVirtualThread(() -> {
                try {
                    boolean sent = feed.publish("Order " + id);
                    context.runOnContext(ignored -> ctx.response().setStatusCode(sent ? 202 : 503).end());
                } catch (Exception failure) {
                    context.runOnContext(ignored -> ctx.fail(503));
                }
            });
        });
        return router;
    }
}
