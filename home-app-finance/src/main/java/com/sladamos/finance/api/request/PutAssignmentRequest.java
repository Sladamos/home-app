package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "PutFinanceAssignmentRequest", description = "Money of an account meant for a purpose, in grosze")
public record PutAssignmentRequest(UUID accountId, ExpensePurpose purpose, Long amount, LocalDate date) {}
