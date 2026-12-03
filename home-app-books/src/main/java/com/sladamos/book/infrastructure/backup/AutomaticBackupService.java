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
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AutomaticBackupService {

    public static final int KEPT_BACKUPS = 7;

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final String FILE_PREFIX = "books-";

    private static final String FILE_SUFFIX = ".zip";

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
            removeOldBackups();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return backup;
    }

    private void removeOldBackups() throws IOException {
        List<Path> oldBackups;
        try (Stream<Path> files = Files.list(backupDirectory)) {
            oldBackups = files.filter(this::isAutomaticBackup)
                    .sorted(Comparator.comparing(Path::getFileName).reversed())
                    .skip(KEPT_BACKUPS)
                    .toList();
        }
        for (Path oldBackup : oldBackups) {
            Files.delete(oldBackup);
        }
    }

    private boolean isAutomaticBackup(Path file) {
        String name = file.getFileName().toString();
        return name.startsWith(FILE_PREFIX) && name.endsWith(FILE_SUFFIX);
    }
}
