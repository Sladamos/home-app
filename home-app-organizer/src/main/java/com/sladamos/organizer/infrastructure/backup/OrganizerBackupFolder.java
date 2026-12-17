package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.OrganizerBackupFile;
import com.sladamos.organizer.application.backup.OrganizerBackupStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OrganizerBackupFolder implements OrganizerBackupStore {

    private static final int KEPT_BACKUPS_OF_TODAY = 2;

    private static final int KEPT_BACKUPS_OF_OTHER_DAYS = 1;

    private static final int DAY_LENGTH = 8;

    private static final String FILE_PREFIX = "organizer-";

    private static final Pattern BACKUP_NAME = Pattern.compile("organizer-\\d{8}-\\d{6}\\.json");

    private final Path folder;

    public OrganizerBackupFolder(@Value("${organizer.backup.directory}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void keep(OrganizerBackupFile backup) {
        Path file = folder.resolve(backup.name());
        try {
            Files.createDirectories(folder);
            Files.write(file, backup.content());
            removeOldBackups(file);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void removeOldBackups(Path newestBackup) throws IOException {
        String today = dayOf(newestBackup);
        List<Path> backups = backupsFromNewest();
        List<Path> backupsOfToday =
                backups.stream().filter(backup -> dayOf(backup).equals(today)).toList();
        List<Path> backupsOfOtherDays =
                backups.stream().filter(backup -> !dayOf(backup).equals(today)).toList();
        deleteAllAfter(KEPT_BACKUPS_OF_TODAY, backupsOfToday);
        deleteAllAfter(KEPT_BACKUPS_OF_OTHER_DAYS, backupsOfOtherDays);
    }

    private List<Path> backupsFromNewest() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(this::isBackup)
                    .sorted(Comparator.comparing(Path::getFileName).reversed())
                    .toList();
        }
    }

    private void deleteAllAfter(int keptBackups, List<Path> backups) throws IOException {
        List<Path> oldBackups = backups.stream().skip(keptBackups).toList();
        for (Path oldBackup : oldBackups) {
            Files.delete(oldBackup);
        }
    }

    private String dayOf(Path backup) {
        String name = backup.getFileName().toString();
        return name.substring(FILE_PREFIX.length(), FILE_PREFIX.length() + DAY_LENGTH);
    }

    private boolean isBackup(Path file) {
        String name = file.getFileName().toString();
        return BACKUP_NAME.matcher(name).matches();
    }
}
