module com.jwebmp.examples.showcase {
    requires com.jwebmp.vertx;
    requires static com.jwebmp.plugins.agcharts;
    requires static com.jwebmp.plugins.aggrid;
    requires static com.jwebmp.plugins.fullcalendar;
    requires static com.jwebmp.plugins.graphing.chartjs;
    requires static com.jwebmp.plugins.d3;
    requires static com.jwebmp.plugins.c3;
    requires static com.jwebmp.plugins.easypiechart;
    requires static com.jwebmp.plugins.jqplot;
    requires static com.jwebmp.core.base.angular.client;
    requires com.guicedee.nativeimage;

    opens com.jwebmp.examples.showcase to com.google.guice, com.jwebmp.vertx;
    provides com.guicedee.client.services.IGuiceDiscovery with com.jwebmp.examples.showcase.Showcase;
    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator with com.jwebmp.examples.showcase.ShowcaseRoutes;
    provides com.guicedee.nativeimage.GuiceNativeConfiguration with com.jwebmp.examples.showcase.ShowcaseNative;
}
