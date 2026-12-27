package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record CruiseWaypointJpaValue(
        @Column(name = "latitude", nullable = false) double latitude,
        @Column(name = "longitude", nullable = false) double longitude,
        @Column(name = "name", nullable = false) String name) {}
