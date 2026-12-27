package com.sladamos.sport.application.backup;

import com.sladamos.sport.domain.contents.SportContents;
import com.sladamos.sport.domain.contents.SportContentsRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    private final Clock clock;

    public SportBackupService(
            SportContentsRepository sportContentsRepository,
            SportBackupFormat sportBackupFormat,
            SportBackupStore sportBackupStore,
            @Qualifier("sportClock") Clock clock) {
        this.sportContentsRepository = sportContentsRepository;
        this.sportBackupFormat = sportBackupFormat;
        this.sportBackupStore = sportBackupStore;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SportBackupFile create() {
        Instant now = clock.instant();
        SportContents contents = sportContentsRepository.current();
        SportBackup backup = new SportBackup(now, contents);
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
                contents.gym().workouts().size());
    }

    public void restore(byte[] file) {
        SportBackup backup = sportBackupFormat.read(file);
        keepCurrent();
        sportContentsRepository.replace(backup.contents());
    }

    private String nameOf(Instant createdAt) {
        LocalDateTime localTime = LocalDateTime.ofInstant(createdAt, clock.getZone());
        return "sport-" + FILE_TIME.format(localTime) + ".zip";
    }
}
