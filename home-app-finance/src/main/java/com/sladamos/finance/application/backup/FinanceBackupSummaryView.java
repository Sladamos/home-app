package com.sladamos.finance.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(requiredProperties = {"createdAt", "operations"})
public record FinanceBackupSummaryView(Instant createdAt, int operations) {}
