package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerBackupService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final OrganizerContentsRepository organizerContentsRepository;
    private final OrganizerBackupFormat organizerBackupFormat;
    private final OrganizerBackupStore organizerBackupStore;
    private final Clock clock;

    public OrganizerBackupService(
            OrganizerContentsRepository organizerContentsRepository,
            OrganizerBackupFormat organizerBackupFormat,
            OrganizerBackupStore organizerBackupStore,
            @Qualifier("organizerClock") Clock clock) {
        this.organizerContentsRepository = organizerContentsRepository;
        this.organizerBackupFormat = organizerBackupFormat;
        this.organizerBackupStore = organizerBackupStore;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public OrganizerBackupFile create() {
        Instant now = clock.instant();
        OrganizerContents contents = organizerContentsRepository.current();
        OrganizerBackup backup = new OrganizerBackup(now, contents);
        byte[] content = organizerBackupFormat.write(backup);
        LocalDateTime localTime = LocalDateTime.ofInstant(now, clock.getZone());
        String name = "organizer-" + FILE_TIME.format(localTime) + ".json";
        return new OrganizerBackupFile(name, content);
    }

    @Transactional(readOnly = true)
    public void keepCurrent() {
        OrganizerBackupFile current = create();
        organizerBackupStore.keep(current);
    }

    public OrganizerBackupSummaryView summaryOf(byte[] file) {
        OrganizerBackup backup = organizerBackupFormat.read(file);
        int tasks = backup.contents().tasks().size();
        int warranties = backup.contents().warranties().warranties().size();
        return new OrganizerBackupSummaryView(backup.createdAt(), tasks, warranties);
    }

    public void restore(byte[] file) {
        OrganizerBackup backup = organizerBackupFormat.read(file);
        keepCurrent();
        organizerContentsRepository.replace(backup.contents());
    }
}
