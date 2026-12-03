package com.jwebmp.examples.orders;

import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;

public final class OrdersNative implements GuiceNativeConfiguration {
    @Override public void configure(GuiceNativeRegistration registration) {
        registration.reflect(Orders.class, OrderFeed.class, OrderRoutes.class, BrokerModule.class, BrokerShutdown.class);
    }
}
