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

@Entity(name = "SportTrip")
@Table(schema = "sport", name = "trip")
public class TripJpaEntity {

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

    @Column(name = "done_on")
    private LocalDate doneOn;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "note")
    private String note;

    @Column(name = "track_id")
    private UUID trackId;

    @Column(name = "route_id")
    private UUID routeId;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected TripJpaEntity() {}

    public TripJpaEntity(UUID id) {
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

    public LocalDate getDoneOn() {
        return doneOn;
    }

    public void setDoneOn(LocalDate doneOn) {
        this.doneOn = doneOn;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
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

    public UUID getRouteId() {
        return routeId;
    }

    public void setRouteId(UUID routeId) {
        this.routeId = routeId;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
