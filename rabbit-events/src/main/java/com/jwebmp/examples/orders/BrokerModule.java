package com.jwebmp.examples.orders;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import io.vertx.core.Vertx;
import io.vertx.rabbitmq.RabbitMQClient;
import io.vertx.rabbitmq.RabbitMQOptions;

public final class BrokerModule extends AbstractModule implements IGuiceModule<BrokerModule> {
    @Provides @Singleton
    RabbitMQClient broker(Vertx vertx) {
        var options = new RabbitMQOptions()
                .setHost(System.getenv("FIXTURE_HOST")).setPort(Integer.parseInt(System.getenv("FIXTURE_PORT")))
                .setUser(System.getenv("FIXTURE_USER")).setPassword(System.getenv("FIXTURE_PASSWORD"))
                .setConnectionTimeout(1500).setReconnectAttempts(0).setAutomaticRecoveryEnabled(false);
        return RabbitMQClient.create(vertx, options);
    }
}
