package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.swim.SwimStyle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "SportSwim")
@Table(schema = "sport", name = "swim")
public class SwimJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "swum_on")
    private LocalDate swumOn;

    @Column(name = "place")
    private String place;

    @Column(name = "pool_length_metres")
    private Integer poolLengthMetres;

    @Column(name = "distance_metres")
    private int distanceMetres;

    @Column(name = "duration_seconds")
    private int durationSeconds;

    @Enumerated(EnumType.STRING)
    @Column(name = "style")
    private SwimStyle style;

    @Column(name = "note")
    private String note;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected SwimJpaEntity() {}

    public SwimJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getSwumOn() {
        return swumOn;
    }

    public void setSwumOn(LocalDate swumOn) {
        this.swumOn = swumOn;
    }

    public String getPlace() {
        return place;
    }

    public void setPlace(String place) {
        this.place = place;
    }

    public Integer getPoolLengthMetres() {
        return poolLengthMetres;
    }

    public void setPoolLengthMetres(Integer poolLengthMetres) {
        this.poolLengthMetres = poolLengthMetres;
    }

    public int getDistanceMetres() {
        return distanceMetres;
    }

    public void setDistanceMetres(int distanceMetres) {
        this.distanceMetres = distanceMetres;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public SwimStyle getStyle() {
        return style;
    }

    public void setStyle(SwimStyle style) {
        this.style = style;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
