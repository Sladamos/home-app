package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity(name = "OrganizerTaskCompletion")
@Table(schema = "organizer", name = "task_completion")
public class TaskCompletionJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "task_id", nullable = false)
    private UUID taskId;

    @Column(name = "done_on", nullable = false)
    private LocalDate doneOn;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "due_time")
    private LocalTime dueTime;

    @Column(name = "scheduled_on")
    private LocalDate scheduledOn;

    @Column(name = "fixed_day")
    private Integer fixedDay;

    @Column(name = "forgotten_on")
    private LocalDate forgottenOn;

    protected TaskCompletionJpaEntity() {}

    public TaskCompletionJpaEntity(UUID id, UUID taskId) {
        this.id = id;
        this.taskId = taskId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTaskId() {
        return taskId;
    }

    public LocalDate getDoneOn() {
        return doneOn;
    }

    public void setDoneOn(LocalDate doneOn) {
        this.doneOn = doneOn;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public void setDueTime(LocalTime dueTime) {
        this.dueTime = dueTime;
    }

    public LocalDate getScheduledOn() {
        return scheduledOn;
    }

    public void setScheduledOn(LocalDate scheduledOn) {
        this.scheduledOn = scheduledOn;
    }

    public Integer getFixedDay() {
        return fixedDay;
    }

    public void setFixedDay(Integer fixedDay) {
        this.fixedDay = fixedDay;
    }

    public LocalDate getForgottenOn() {
        return forgottenOn;
    }

    public void setForgottenOn(LocalDate forgottenOn) {
        this.forgottenOn = forgottenOn;
    }
}
