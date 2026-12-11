package com.sladamos.finance.application.backup;

import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.contents.FinanceContentsRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceBackupService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final FinanceContentsRepository financeContentsRepository;
    private final FinanceBackupFormat financeBackupFormat;
    private final FinanceBackupStore financeBackupStore;
    private final Clock clock;

    public FinanceBackupService(
            FinanceContentsRepository financeContentsRepository,
            FinanceBackupFormat financeBackupFormat,
            FinanceBackupStore financeBackupStore,
            @Qualifier("financeClock") Clock clock) {
        this.financeContentsRepository = financeContentsRepository;
        this.financeBackupFormat = financeBackupFormat;
        this.financeBackupStore = financeBackupStore;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public FinanceBackupFile create() {
        Instant now = clock.instant();
        FinanceContents contents = financeContentsRepository.current();
        FinanceBackup backup = new FinanceBackup(now, contents);
        byte[] content = financeBackupFormat.write(backup);
        LocalDateTime localTime = LocalDateTime.ofInstant(now, clock.getZone());
        String name = "finance-" + FILE_TIME.format(localTime) + ".json";
        return new FinanceBackupFile(name, content);
    }

    @Transactional(readOnly = true)
    public void keepCurrent() {
        FinanceBackupFile current = create();
        financeBackupStore.keep(current);
    }

    public FinanceBackupSummaryView summaryOf(byte[] file) {
        FinanceBackup backup = financeBackupFormat.read(file);
        int operations = backup.contents().operations().size();
        return new FinanceBackupSummaryView(backup.createdAt(), operations);
    }

    public void restore(byte[] file) {
        FinanceBackup backup = financeBackupFormat.read(file);
        keepCurrent();
        financeContentsRepository.replace(backup.contents());
    }
}
