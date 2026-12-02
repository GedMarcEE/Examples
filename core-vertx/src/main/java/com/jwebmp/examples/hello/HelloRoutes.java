package com.jwebmp.examples.hello;

import com.google.inject.Inject;
import com.guicedee.client.services.websocket.IGuicedWebSocket;
import com.guicedee.modules.services.jsonrepresentation.IJsonRepresentation;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import com.jwebmp.core.base.ajax.AjaxCall;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.ServerWebSocket;
import io.vertx.ext.web.Router;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.UUID;

public final class HelloRoutes implements VertxRouterConfigurator<HelloRoutes> {
    @Inject private Vertx vertx;
    @Inject private IGuicedWebSocket bridge;

    @Override
    public Router builder(Router router) {
        Buffer script;
        try (var stream = Objects.requireNonNull(HelloRoutes.class.getResourceAsStream("/assets/hello.js"))) {
            script = Buffer.buffer(stream.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load the greeting script", e);
        }
        router.get("/assets/hello.js").handler(ctx -> ctx.response()
                .putHeader("Content-Type", "text/javascript; charset=utf-8").end(script));
        router.get("/events").handler(ctx -> ctx.request().toWebSocket()
                .onSuccess(this::subscribe).onFailure(ctx::fail));
        return router;
    }

    private void subscribe(ServerWebSocket socket) {
        String group = "hello-" + UUID.randomUUID();
        var consumer = vertx.eventBus().<String>localConsumer("/toStomp/" + group);
        consumer.handler(message -> socket.writeTextMessage(message.body()));
        socket.closeHandler(unused -> consumer.unregister());
        socket.textMessageHandler(frame -> {
            try {
                AjaxCall<?> event = IJsonRepresentation.From(frame, AjaxCall.class);
                String correlation = event.getParameters().get("correlation");
                if (!"greeting".equals(event.getComponentId()) || correlation == null || correlation.length() > 64) {
                    socket.close((short) 1008, "Invalid greeting event");
                    return;
                }
                bridge.broadcastMessage(group, "Hello " + correlation);
            } catch (IOException | RuntimeException invalid) {
                socket.close((short) 1007, "Invalid event");
            }
        });
    }
}
