package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.application.backup.FinanceBackupFile;
import com.sladamos.finance.application.backup.FinanceBackupStore;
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
public class FinanceBackupFolder implements FinanceBackupStore {

    private static final int KEPT_BACKUPS = 7;

    private static final Pattern BACKUP_NAME = Pattern.compile("finance-\\d{8}-\\d{6}\\.json");

    private final Path folder;

    public FinanceBackupFolder(@Value("${finance.backup.directory}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void keep(FinanceBackupFile backup) {
        Path file = folder.resolve(backup.name());
        try {
            Files.createDirectories(folder);
            Files.write(file, backup.content());
            removeOldBackups();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void removeOldBackups() throws IOException {
        List<Path> oldBackups;
        try (Stream<Path> files = Files.list(folder)) {
            oldBackups = files.filter(this::isBackup)
                    .sorted(Comparator.comparing(Path::getFileName).reversed())
                    .skip(KEPT_BACKUPS)
                    .toList();
        }
        for (Path oldBackup : oldBackups) {
            Files.delete(oldBackup);
        }
    }

    private boolean isBackup(Path file) {
        String name = file.getFileName().toString();
        return BACKUP_NAME.matcher(name).matches();
    }
}
