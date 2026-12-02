module com.jwebmp.examples.hello {
    requires com.jwebmp.vertx;
    requires com.guicedee.nativeimage;

    opens com.jwebmp.examples.hello to com.google.guice, com.jwebmp.vertx;
    provides com.guicedee.client.services.IGuiceDiscovery with com.jwebmp.examples.hello.HelloApplication;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.jwebmp.examples.hello.HelloRoutes;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with com.jwebmp.examples.hello.HelloNativeConfiguration;
}
