package com.sladamos.organizer.infrastructure.persistence;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Keeps the last read of the cloud database and gives it back while the database has not changed. */
public class KeptRead<T> {

    private final AtomicReference<VersionedRead<T>> lastRead = new AtomicReference<>();

    public T valueFor(Optional<Long> version, Supplier<T> reading) {
        if (version.isEmpty()) {
            return reading.get();
        }
        long current = version.get();
        VersionedRead<T> known = lastRead.get();
        if (known != null && known.version() == current) {
            return known.value();
        }
        T value = reading.get();
        lastRead.set(new VersionedRead<>(current, value));
        return value;
    }

    public record VersionedRead<T>(long version, T value) {}
}
