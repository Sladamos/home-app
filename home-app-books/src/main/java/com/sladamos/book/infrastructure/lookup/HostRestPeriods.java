package com.sladamos.book.infrastructure.lookup;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class HostRestPeriods {

    private static final Duration DEFAULT_REST = Duration.ofMinutes(1);

    private static final Duration LONGEST_REST = Duration.ofMinutes(10);

    private final Clock clock;

    private final Map<String, Instant> restingUntil = new HashMap<>();

    public HostRestPeriods(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean isResting(String host) {
        Instant until = restingUntil.get(host);
        return until != null && until.isAfter(clock.instant());
    }

    public synchronized void rest(String host, Optional<String> retryAfter) {
        Duration asked = retryAfter.flatMap(this::secondsOf).orElse(DEFAULT_REST);
        Duration notTooLong = asked.compareTo(LONGEST_REST) > 0 ? LONGEST_REST : asked;
        Duration rest = notTooLong.compareTo(DEFAULT_REST) < 0 ? DEFAULT_REST : notTooLong;
        restingUntil.put(host, clock.instant().plus(rest));
    }

    private Optional<Duration> secondsOf(String retryAfter) {
        String value = retryAfter.strip();
        return value.matches("\\d{1,6}") ? Optional.of(Duration.ofSeconds(Long.parseLong(value))) : Optional.empty();
    }
}
