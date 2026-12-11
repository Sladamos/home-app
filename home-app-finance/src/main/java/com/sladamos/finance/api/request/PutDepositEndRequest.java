package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "PutFinanceDepositEndRequest", description = "Amounts are in grosze")
public record PutDepositEndRequest(
        UUID transferId,
        UUID interestId,
        LocalDate date,
        UUID toAccountId,
        Long returnedAmount,
        Long interest,
        String interestTitle) {}
