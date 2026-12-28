package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "SportWeight")
@Table(schema = "sport", name = "weight")
public class WeightJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "measured_on")
    private LocalDate measuredOn;

    @Column(name = "weight_grams")
    private int weightGrams;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected WeightJpaEntity() {}

    public WeightJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getMeasuredOn() {
        return measuredOn;
    }

    public void setMeasuredOn(LocalDate measuredOn) {
        this.measuredOn = measuredOn;
    }

    public int getWeightGrams() {
        return weightGrams;
    }

    public void setWeightGrams(int weightGrams) {
        this.weightGrams = weightGrams;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
