package com.sladamos.finance.application.backup;

import com.sladamos.finance.domain.contents.FinanceContents;
import java.time.Instant;

public record FinanceBackup(Instant createdAt, FinanceContents contents) {}
