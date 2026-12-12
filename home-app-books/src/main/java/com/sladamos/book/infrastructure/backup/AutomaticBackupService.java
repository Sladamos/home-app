package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.application.backup.ExportLibraryCommand;
import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.TableLanguage;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AutomaticBackupService {

    private static final int KEPT_BACKUPS_OF_TODAY = 2;

    private static final int KEPT_BACKUPS_OF_OTHER_DAYS = 1;

    private static final int DAY_LENGTH = 8;

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final String FILE_PREFIX = "books-";

    private static final String FILE_SUFFIX = ".zip";

    private static final Pattern BACKUP_NAME = Pattern.compile("books-\\d{8}-\\d{6}\\.zip");

    private final LibraryBackupService libraryBackupService;

    private final Path backupDirectory;

    private final Clock clock;

    public AutomaticBackupService(
            LibraryBackupService libraryBackupService,
            @Value("${books.backup.directory}") Path backupDirectory,
            Clock clock) {
        this.libraryBackupService = libraryBackupService;
        this.backupDirectory = backupDirectory;
        this.clock = clock;
    }

    public Path createBackup() {
        Path backup = backupDirectory.resolve(FILE_PREFIX + FILE_TIME.format(LocalDateTime.now(clock)) + FILE_SUFFIX);
        try {
            Files.createDirectories(backupDirectory);
            try (OutputStream output = Files.newOutputStream(backup)) {
                libraryBackupService.export(new ExportLibraryCommand(LibraryFileFormat.ZIP, TableLanguage.EN), output);
            }
            removeOldBackups(backup);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return backup;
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
        try (Stream<Path> files = Files.list(backupDirectory)) {
            return files.filter(this::isAutomaticBackup)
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

    private boolean isAutomaticBackup(Path file) {
        String name = file.getFileName().toString();
        return BACKUP_NAME.matcher(name).matches();
    }
}
