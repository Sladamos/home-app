package com.sladamos.finance.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalDate;
import java.util.UUID;

@Embeddable
public record GoalEntryJpaValue(
        @Column(name = "entry_id", nullable = false) UUID entryId,
        @Column(name = "amount", nullable = false) long amount,
        @Column(name = "entry_date", nullable = false) LocalDate date) {}
