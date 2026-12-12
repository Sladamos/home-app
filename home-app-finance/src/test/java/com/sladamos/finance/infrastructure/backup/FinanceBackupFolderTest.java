package com.sladamos.finance.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.application.backup.FinanceBackupFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FinanceBackupFolderTest {

    @TempDir
    private Path folder;

    private FinanceBackupFile backupOfDay(int day) {
        return new FinanceBackupFile("finance-2026120" + day + "-120000.json", new byte[] {1, 2});
    }

    private void keepFourBackupsOfOneDay() {
        FinanceBackupFolder financeBackupFolder = new FinanceBackupFolder(folder);
        for (int minute = 1; minute <= 4; minute++) {
            FinanceBackupFile backup =
                    new FinanceBackupFile("finance-20261201-120" + minute + "00.json", new byte[] {1, 2});
            financeBackupFolder.keep(backup);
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

        new FinanceBackupFolder(missing).keep(backupOfDay(1));

        assertThat(missing.resolve("finance-20261201-120000.json")).hasBinaryContent(new byte[] {1, 2});
    }

    @Test
    void keepsTheNewestBackupOfAnEarlierDayAndEveryOtherFile() throws IOException {
        Files.writeString(folder.resolve("books-20261101-030000.zip"), "library");
        Files.writeString(folder.resolve("finance-notes.txt"), "notes");
        FinanceBackupFolder financeBackupFolder = new FinanceBackupFolder(folder);

        for (int day = 1; day <= 9; day++) {
            FinanceBackupFile backup = backupOfDay(day);
            financeBackupFolder.keep(backup);
        }

        assertThat(filesIn(folder))
                .containsExactly(
                        "books-20261101-030000.zip",
                        "finance-20261208-120000.json",
                        "finance-20261209-120000.json",
                        "finance-notes.txt");
    }

    @Test
    void keepsTwoBackupsOfTodayAndTheNewestOfAnEarlierDay() throws IOException {
        Files.writeString(folder.resolve("finance-20261125-080000.json"), "older day");
        Files.writeString(folder.resolve("finance-20261128-080000.json"), "earlier that day");
        Files.writeString(folder.resolve("finance-20261128-200000.json"), "last of the previous day");

        keepFourBackupsOfOneDay();

        assertThat(filesIn(folder))
                .containsExactly(
                        "finance-20261128-200000.json", "finance-20261201-120300.json", "finance-20261201-120400.json");
    }

    @Test
    void keepsTwoBackupsWhenAllAreOfToday() throws IOException {
        keepFourBackupsOfOneDay();

        assertThat(filesIn(folder)).containsExactly("finance-20261201-120300.json", "finance-20261201-120400.json");
    }

    @Test
    void reportsAFolderThatCannotBeUsed() throws IOException {
        Path file = Files.writeString(folder.resolve("taken"), "a file, not a folder");
        FinanceBackupFolder financeBackupFolder = new FinanceBackupFolder(file);
        FinanceBackupFile backup = backupOfDay(1);

        assertThatThrownBy(() -> financeBackupFolder.keep(backup)).isInstanceOf(UncheckedIOException.class);
    }
}
