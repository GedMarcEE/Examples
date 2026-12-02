package com.jwebmp.examples.hello;

import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;

public final class HelloNativeConfiguration implements GuiceNativeConfiguration {
    @Override
    public void configure(GuiceNativeRegistration registration) {
        registration.reflect(HelloApplication.class, HelloRoutes.class, HelloPage.class);
    }
}
