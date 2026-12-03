package com.jwebmp.examples.orders;

import com.guicedee.client.annotations.EnvironmentProperty;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import java.util.List;

@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
@EnvironmentProperty(name = "HTTP_HOST", value = "127.0.0.1")
public final class Orders implements IGuiceDiscovery<Orders> {
    public static void main(String[] args) { GuiceApplication.run(Orders.class); }
    @Override public List<Class<?>> classes() { return List.of(OrderRoutes.class); }
}
