package com.sladamos.organizer.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.application.backup.OrganizerBackupFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OrganizerBackupFolderTest {

    @TempDir
    private Path folder;

    private OrganizerBackupFile backupOfDay(int day) {
        return new OrganizerBackupFile("organizer-2026120" + day + "-120000.json", new byte[] {1, 2});
    }

    private void keepFourBackupsOfOneDay() {
        OrganizerBackupFolder organizerBackupFolder = new OrganizerBackupFolder(folder);
        for (int minute = 1; minute <= 4; minute++) {
            OrganizerBackupFile backup =
                    new OrganizerBackupFile("organizer-20261201-120" + minute + "00.json", new byte[] {1, 2});
            organizerBackupFolder.keep(backup);
        }
    }

    private List<String> filesIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void createsTheFolderAndWritesTheFile() {
        Path missing = folder.resolve("HomeApp/backup");

        new OrganizerBackupFolder(missing).keep(backupOfDay(1));

        assertThat(missing.resolve("organizer-20261201-120000.json")).hasBinaryContent(new byte[] {1, 2});
    }

    @Test
    void keepsTheNewestBackupOfAnEarlierDayAndEveryOtherFile() throws IOException {
        Files.writeString(folder.resolve("books-20261101-030000.zip"), "library");
        Files.writeString(folder.resolve("organizer-notes.txt"), "notes");
        OrganizerBackupFolder organizerBackupFolder = new OrganizerBackupFolder(folder);

        for (int day = 1; day <= 9; day++) {
            OrganizerBackupFile backup = backupOfDay(day);
            organizerBackupFolder.keep(backup);
        }

        assertThat(filesIn(folder))
                .containsExactly(
                        "books-20261101-030000.zip",
                        "organizer-20261208-120000.json",
                        "organizer-20261209-120000.json",
                        "organizer-notes.txt");
    }

    @Test
    void keepsTwoBackupsOfTodayAndTheNewestOfAnEarlierDay() throws IOException {
        Files.writeString(folder.resolve("organizer-20261125-080000.json"), "older day");
        Files.writeString(folder.resolve("organizer-20261128-080000.json"), "earlier that day");
        Files.writeString(folder.resolve("organizer-20261128-200000.json"), "last of the previous day");

        keepFourBackupsOfOneDay();

        assertThat(filesIn(folder))
                .containsExactly(
                        "organizer-20261128-200000.json",
                        "organizer-20261201-120300.json",
                        "organizer-20261201-120400.json");
    }

    @Test
    void keepsTwoBackupsWhenAllAreOfToday() throws IOException {
        keepFourBackupsOfOneDay();

        assertThat(filesIn(folder)).containsExactly("organizer-20261201-120300.json", "organizer-20261201-120400.json");
    }

    @Test
    void reportsAFolderThatCannotBeUsed() throws IOException {
        Path file = Files.writeString(folder.resolve("taken"), "a file, not a folder");
        OrganizerBackupFolder organizerBackupFolder = new OrganizerBackupFolder(file);
        OrganizerBackupFile backup = backupOfDay(1);

        assertThatThrownBy(() -> organizerBackupFolder.keep(backup)).isInstanceOf(UncheckedIOException.class);
    }
}
