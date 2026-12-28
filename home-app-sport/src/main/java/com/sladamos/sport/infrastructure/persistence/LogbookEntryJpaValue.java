package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.sailing.WindDirection;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDateTime;
import java.util.UUID;

@Embeddable
public record LogbookEntryJpaValue(
        @Column(name = "id", nullable = false) UUID id,
        @Column(name = "written_at", nullable = false) LocalDateTime writtenAt,
        @Column(name = "wind_force", nullable = false) int windForce,
        @Enumerated(EnumType.STRING) @Column(name = "wind_direction", nullable = false) WindDirection windDirection,
        @Column(name = "course_degrees") Integer course,
        @Column(name = "entry_text", nullable = false) String text) {}
