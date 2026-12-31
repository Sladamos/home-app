package com.sladamos.trips.infrastructure.backup;

import com.sladamos.trips.application.backup.TripsBackupFile;
import com.sladamos.trips.application.backup.TripsBackupStore;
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
public class TripsBackupFolder implements TripsBackupStore {

    private static final int KEPT_BACKUPS = 3;

    private static final Pattern BACKUP_NAME = Pattern.compile("trips-\\d{8}-\\d{6}\\.zip");

    private final Path folder;

    public TripsBackupFolder(@Value("${trips.backup.directory}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void keep(TripsBackupFile backup) {
        try {
            Files.createDirectories(folder);
            Files.write(folder.resolve(backup.name()), backup.content());
            removeOldBackups();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void removeOldBackups() throws IOException {
        for (Path oldBackup : oldBackups()) {
            Files.delete(oldBackup);
        }
    }

    private List<Path> oldBackups() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(this::isBackup)
                    .sorted(Comparator.comparing(Path::getFileName).reversed())
                    .skip(KEPT_BACKUPS)
                    .toList();
        }
    }

    private boolean isBackup(Path file) {
        String name = file.getFileName().toString();
        return BACKUP_NAME.matcher(name).matches();
    }
}
