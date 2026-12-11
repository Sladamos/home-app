package com.sladamos.finance.infrastructure.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.sladamos.HomeApp;
import com.sladamos.finance.application.backup.FinanceBackupFormat;
import com.sladamos.finance.application.backup.FinanceBackupService;
import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.contents.FinanceContentsRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@Transactional
class FinanceBackupSchedulerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-11T03:30:00Z"), ZoneOffset.UTC);

    @TempDir
    private Path folder;

    @Autowired
    private FinanceContentsRepository financeContentsRepository;

    @Autowired
    private FinanceBackupFormat financeBackupFormat;

    private FinanceBackupScheduler schedulerKeepingIn(Path directory) {
        FinanceBackupService financeBackupService = new FinanceBackupService(
                financeContentsRepository, financeBackupFormat, new FinanceBackupFolder(directory), clock);
        return new FinanceBackupScheduler(financeBackupService);
    }

    @Test
    void writesAFileThatCanBeReadBack() throws IOException {
        schedulerKeepingIn(folder).backUp();

        try (Stream<Path> files = Files.list(folder)) {
            List<Path> written = files.toList();
            assertThat(written)
                    .extracting(Path::getFileName)
                    .extracting(Path::toString)
                    .containsExactly("finance-20261211-033000.json");
            byte[] content = Files.readAllBytes(written.getFirst());
            FinanceContents current = financeContentsRepository.current();
            assertThat(financeBackupFormat.read(content).contents()).isEqualTo(current);
        }
    }

    @Test
    void keepsTheApplicationRunningWhenTheFolderCannotBeUsed() throws IOException {
        Path file = Files.writeString(folder.resolve("taken"), "a file, not a folder");
        FinanceBackupScheduler financeBackupScheduler = schedulerKeepingIn(file);

        assertThatCode(financeBackupScheduler::backUp).doesNotThrowAnyException();
    }
}
