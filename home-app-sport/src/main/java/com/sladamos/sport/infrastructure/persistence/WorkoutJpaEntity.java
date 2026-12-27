package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity(name = "SportWorkout")
@Table(schema = "sport", name = "workout")
public class WorkoutJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "trained_on")
    private LocalDate trainedOn;

    @Column(name = "name")
    private String name;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "note")
    private String note;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    @ElementCollection
    @CollectionTable(
            schema = "sport",
            name = "workout_exercise",
            joinColumns = @JoinColumn(name = "workout_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<WorkoutExerciseJpaValue> exercises = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            schema = "sport",
            name = "workout_set",
            joinColumns = @JoinColumn(name = "workout_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<WorkoutSetJpaValue> sets = new ArrayList<>();

    protected WorkoutJpaEntity() {}

    public WorkoutJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getTrainedOn() {
        return trainedOn;
    }

    public void setTrainedOn(LocalDate trainedOn) {
        this.trainedOn = trainedOn;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }

    public List<WorkoutExerciseJpaValue> getExercises() {
        return List.copyOf(exercises);
    }

    public void changeExercises(List<WorkoutExerciseJpaValue> newExercises) {
        exercises.clear();
        exercises.addAll(newExercises);
    }

    public List<WorkoutSetJpaValue> getSets() {
        return List.copyOf(sets);
    }

    public void changeSets(List<WorkoutSetJpaValue> newSets) {
        sets.clear();
        sets.addAll(newSets);
    }
}
