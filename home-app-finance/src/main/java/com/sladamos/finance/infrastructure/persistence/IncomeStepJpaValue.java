package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.recurring.IncomeStepType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.UUID;

@Embeddable
public record IncomeStepJpaValue(
        @Enumerated(EnumType.STRING) @Column(name = "step_type", nullable = false, length = 10) IncomeStepType type,
        @Column(name = "amount", nullable = false) long amount,
        @Column(name = "account_id") UUID accountId,
        @Enumerated(EnumType.STRING) @Column(name = "purpose", length = 10) ExpensePurpose purpose) {}
