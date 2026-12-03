open module com.jwebmp.examples.orders {
    requires com.jwebmp.rabbit;
    requires com.guicedee.nativeimage;
    requires com.rabbitmq.client;
    provides com.guicedee.client.services.IGuiceDiscovery with com.jwebmp.examples.orders.Orders;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.jwebmp.examples.orders.OrderRoutes;
    provides com.guicedee.client.services.lifecycle.IGuiceModule with com.jwebmp.examples.orders.BrokerModule;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with com.jwebmp.examples.orders.BrokerShutdown;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with com.jwebmp.examples.orders.OrdersNative;
    uses com.guicedee.client.services.websocket.GuicedWebSocketOnAddToGroup;
    uses com.guicedee.client.services.websocket.GuicedWebSocketOnPublish;
    uses com.guicedee.client.services.websocket.GuicedWebSocketOnRemoveFromGroup;
}
