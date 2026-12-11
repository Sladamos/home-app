package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.UUID;

@Embeddable
public record ExpensePartJpaValue(
        @Column(name = "kind_id", nullable = false) UUID kindId,
        @Enumerated(EnumType.STRING) @Column(name = "purpose", nullable = false, length = 10) ExpensePurpose purpose,
        @Column(name = "name", nullable = false, length = 200) String name,
        @Column(name = "amount", nullable = false) long amount) {}
