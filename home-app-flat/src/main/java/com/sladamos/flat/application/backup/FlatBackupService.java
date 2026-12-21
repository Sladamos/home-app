package com.sladamos.flat.application.backup;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.application.sharing.FlatConnection;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import com.sladamos.flat.domain.person.Person;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatBackupService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final FlatContentsRepository flatContentsRepository;
    private final FlatBackupFormat flatBackupFormat;
    private final FlatBackupStore flatBackupStore;
    private final FlatConnection flatConnection;
    private final Clock clock;

    public FlatBackupService(
            FlatContentsRepository flatContentsRepository,
            FlatBackupFormat flatBackupFormat,
            FlatBackupStore flatBackupStore,
            FlatConnection flatConnection,
            @Qualifier("flatClock") Clock clock) {
        this.flatContentsRepository = flatContentsRepository;
        this.flatBackupFormat = flatBackupFormat;
        this.flatBackupStore = flatBackupStore;
        this.flatConnection = flatConnection;
        this.clock = clock;
    }

    @FlatTransactional(readOnly = true)
    public FlatBackupFile create() {
        FlatPhotoFiles photos = flatContentsRepository.photos();
        return fileWith(photos);
    }

    /** Photos stay out of the daily copy, so it does not download all of them from the cloud every day. */
    @FlatTransactional(readOnly = true)
    public void keepWithoutPhotos() {
        FlatPhotoFiles none = new FlatPhotoFiles(Map.of());
        FlatBackupFile file = fileWith(none);
        flatBackupStore.keep(file);
    }

    public FlatBackupSummaryView summaryOf(byte[] file) {
        FlatBackup backup = flatBackupFormat.read(file);
        int flats = backup.contents().rowsOf("flat").size();
        int photos = backup.photos().contentById().size();
        return new FlatBackupSummaryView(backup.createdAt(), flats, photos);
    }

    public void restore(byte[] file) {
        if (flatConnection.currentPerson() == Person.GUEST) {
            throw new FlatRuleViolationException("flat.backup.shared");
        }
        FlatBackup backup = flatBackupFormat.read(file);
        FlatBackupFile previous = create();
        flatBackupStore.keep(previous);
        flatContentsRepository.replace(backup.contents(), backup.photos());
    }

    private FlatBackupFile fileWith(FlatPhotoFiles photos) {
        Instant now = clock.instant();
        FlatContents contents = flatContentsRepository.current();
        byte[] content = flatBackupFormat.write(new FlatBackup(now, contents, photos));
        LocalDateTime localTime = LocalDateTime.ofInstant(now, clock.getZone());
        return new FlatBackupFile("flat-" + FILE_TIME.format(localTime) + ".zip", content);
    }
}
