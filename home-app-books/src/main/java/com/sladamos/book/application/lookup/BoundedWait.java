package com.sladamos.book.application.lookup;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BoundedWait {

    private static final Logger LOG = LoggerFactory.getLogger(BoundedWait.class);

    private final Clock clock;

    public BoundedWait(Clock clock) {
        this.clock = clock;
    }

    public <T> T resultOf(Future<T> future, Instant deadline, WaitFallback<T> fallback) {
        Duration left = Duration.between(clock.instant(), deadline);
        try {
            return future.get(Math.max(left.toMillis(), 0), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            future.cancel(true);
            LOG.warn("{} took too long", fallback.what());
            return fallback.value();
        } catch (ExecutionException exception) {
            LOG.warn("{} failed: {}", fallback.what(), exception.getCause().toString());
            return fallback.value();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return fallback.value();
        }
    }
}
