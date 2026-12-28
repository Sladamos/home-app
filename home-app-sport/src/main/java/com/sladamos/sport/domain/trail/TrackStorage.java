package com.sladamos.sport.domain.trail;

import java.util.Optional;

public interface TrackStorage {

    void store(TrackId id, TrackLine line);

    void storeFile(TrackId id, byte[] file);

    Optional<TrackLine> line(TrackId id);

    Optional<byte[]> file(TrackId id);

    void remove(TrackId id);
}
