package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity(name = "SportTrainingPlan")
@Table(schema = "sport", name = "training_plan")
public class TrainingPlanJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "name")
    private String name;

    @Column(name = "active")
    private boolean active;

    @ElementCollection
    @CollectionTable(schema = "sport", name = "plan_day", joinColumns = @JoinColumn(name = "plan_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<PlanDayJpaValue> days = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            schema = "sport",
            name = "plan_exercise",
            joinColumns = @JoinColumn(name = "plan_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<PlanExerciseJpaValue> exercises = new ArrayList<>();

    protected TrainingPlanJpaEntity() {}

    public TrainingPlanJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<PlanDayJpaValue> getDays() {
        return List.copyOf(days);
    }

    public void changeDays(List<PlanDayJpaValue> newDays) {
        days.clear();
        days.addAll(newDays);
    }

    public List<PlanExerciseJpaValue> getExercises() {
        return List.copyOf(exercises);
    }

    public void changeExercises(List<PlanExerciseJpaValue> newExercises) {
        exercises.clear();
        exercises.addAll(newExercises);
    }
}
