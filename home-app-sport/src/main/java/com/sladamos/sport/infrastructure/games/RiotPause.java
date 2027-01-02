package com.sladamos.sport.infrastructure.games;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class RiotPause {

    private final Clock clock;
    private final AtomicReference<Instant> waitingUntil = new AtomicReference<>(Instant.MIN);

    public RiotPause(@Qualifier("sportClock") Clock clock) {
        this.clock = clock;
    }

    public void waitFor(Duration duration) {
        Instant until = clock.instant().plus(duration);
        waitingUntil.accumulateAndGet(until, (known, fresh) -> fresh.isAfter(known) ? fresh : known);
    }

    public boolean waiting() {
        return waitingAt(clock.instant());
    }

    public boolean waitingAt(Instant moment) {
        return moment.isBefore(waitingUntil.get());
    }
}
