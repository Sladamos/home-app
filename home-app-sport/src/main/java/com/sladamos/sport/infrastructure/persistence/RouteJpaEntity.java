package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.trail.TrailKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "SportRoute")
@Table(schema = "sport", name = "route")
public class RouteJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind")
    private TrailKind kind;

    @Column(name = "name")
    private String name;

    @Column(name = "region")
    private String region;

    @Column(name = "estimated_seconds")
    private Integer estimatedSeconds;

    @Column(name = "note")
    private String note;

    @Column(name = "track_id")
    private UUID trackId;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected RouteJpaEntity() {}

    public RouteJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public TrailKind getKind() {
        return kind;
    }

    public void setKind(TrailKind kind) {
        this.kind = kind;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public Integer getEstimatedSeconds() {
        return estimatedSeconds;
    }

    public void setEstimatedSeconds(Integer estimatedSeconds) {
        this.estimatedSeconds = estimatedSeconds;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public UUID getTrackId() {
        return trackId;
    }

    public void setTrackId(UUID trackId) {
        this.trackId = trackId;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
