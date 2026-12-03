package com.jwebmp.examples.orders;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import java.util.concurrent.TimeUnit;

public final class BrokerShutdown implements IGuicePreDestroy<BrokerShutdown> {
    @Override public Integer shutdownSortOrder() { return -1000; }
    @Override public void onDestroy() {
        try {
            IGuiceContext.get(OrderFeed.class).stop().toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
        } catch (Exception error) {
            throw new IllegalStateException("Could not stop order feed", error);
        }
    }
}
