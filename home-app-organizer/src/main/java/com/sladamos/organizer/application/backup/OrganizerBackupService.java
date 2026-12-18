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
    public OrganizerBackup current() {
        Instant now = clock.instant();
        OrganizerContents contents = organizerContentsRepository.current();
        return new OrganizerBackup(now, contents);
    }

    @Transactional(readOnly = true)
    public void keepCurrent() {
        OrganizerBackup backup = current();
        byte[] content = organizerBackupFormat.write(backup);
        String name = nameOf(backup) + ".json";
        organizerBackupStore.keep(new OrganizerBackupFile(name, content));
    }

    public void replaceWith(OrganizerBackup backup) {
        keepCurrent();
        organizerContentsRepository.replace(backup.contents());
    }

    public String nameOf(OrganizerBackup backup) {
        LocalDateTime localTime = LocalDateTime.ofInstant(backup.createdAt(), clock.getZone());
        return "organizer-" + FILE_TIME.format(localTime);
    }
}
