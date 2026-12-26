package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;

@Embeddable
public record PlanDayJpaValue(
        @Column(name = "name", nullable = false, length = 60) String name,
        @Enumerated(EnumType.STRING) @Column(name = "weekday", nullable = false, length = 10) DayOfWeek weekday) {}
