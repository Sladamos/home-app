package com.sladamos.sport.application.backup;

import com.sladamos.sport.domain.contents.SportContents;
import com.sladamos.sport.domain.trail.TrackFile;
import java.time.Instant;
import java.util.List;

public record SportBackup(Instant createdAt, SportContents contents, List<TrackFile> trackFiles) {

    public SportBackup {
        trackFiles = trackFiles == null ? List.of() : List.copyOf(trackFiles);
    }
}
