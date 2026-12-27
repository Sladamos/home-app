package com.sladamos.sport.application.backup;

import com.sladamos.sport.domain.contents.SportContents;
import com.sladamos.sport.domain.contents.SportContentsRepository;
import com.sladamos.sport.domain.contents.TrailContents;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackFile;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackStorage;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportBackupService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final SportContentsRepository sportContentsRepository;
    private final SportBackupFormat sportBackupFormat;
    private final SportBackupStore sportBackupStore;
    private final TrackStorage trackStorage;
    private final Clock clock;

    public SportBackupService(
            SportContentsRepository sportContentsRepository,
            SportBackupFormat sportBackupFormat,
            SportBackupStore sportBackupStore,
            TrackStorage trackStorage,
            @Qualifier("sportClock") Clock clock) {
        this.sportContentsRepository = sportContentsRepository;
        this.sportBackupFormat = sportBackupFormat;
        this.sportBackupStore = sportBackupStore;
        this.trackStorage = trackStorage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SportBackupFile create() {
        Instant now = clock.instant();
        SportContents contents = sportContentsRepository.current();
        List<TrackFile> trackFiles =
                contents.trails().tracks().stream().map(this::fileOf).toList();
        SportBackup backup = new SportBackup(now, contents, trackFiles);
        byte[] content = sportBackupFormat.write(backup);
        return new SportBackupFile(nameOf(now), content);
    }

    @Transactional(readOnly = true)
    public void keepCurrent() {
        SportBackupFile backup = create();
        sportBackupStore.keep(backup);
    }

    @Transactional(readOnly = true)
    public SportBackupSummaryView summaryOf(byte[] file) {
        SportBackup backup = sportBackupFormat.read(file);
        SportContents contents = backup.contents();
        return new SportBackupSummaryView(
                backup.createdAt(),
                contents.swims().size(),
                contents.weights().size(),
                contents.bloodPressures().size(),
                contents.gym().exercises().size(),
                contents.gym().plans().size(),
                contents.gym().workouts().size(),
                contents.trails().routes().size(),
                contents.trails().trips().size(),
                contents.cruises().size());
    }

    public void restore(byte[] file) {
        SportBackup backup = sportBackupFormat.read(file);
        requireEveryTrackFile(backup);
        keepCurrent();
        backup.trackFiles().forEach(trackFile -> trackStorage.storeFile(trackFile.id(), trackFile.content()));
        sportContentsRepository.replace(backup.contents());
    }

    private TrackFile fileOf(Track track) {
        byte[] content = trackStorage
                .file(track.id())
                .orElseThrow(() -> new SportRuleViolationException("sport.track.fileMissing"));
        return new TrackFile(track.id(), content);
    }

    private void requireEveryTrackFile(SportBackup backup) {
        TrailContents trails = backup.contents().trails();
        Set<TrackId> withFiles = backup.trackFiles().stream().map(TrackFile::id).collect(Collectors.toSet());
        boolean missing = trails.tracks().stream().map(Track::id).anyMatch(id -> !withFiles.contains(id));
        if (missing) {
            throw new SportRuleViolationException("sport.backup.format");
        }
    }

    private String nameOf(Instant createdAt) {
        LocalDateTime localTime = LocalDateTime.ofInstant(createdAt, clock.getZone());
        return "sport-" + FILE_TIME.format(localTime) + ".zip";
    }
}
