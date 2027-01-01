package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity(name = "OrganizerShownReminder")
@Table(schema = "organizer", name = "shown_reminder")
public class ShownReminderJpaEntity {

    @Id
    @Column(name = "task_id")
    private UUID taskId;

    @Column(name = "shown_at", nullable = false)
    private LocalDateTime shownAt;

    protected ShownReminderJpaEntity() {}

    public ShownReminderJpaEntity(UUID taskId) {
        this.taskId = taskId;
    }

    public UUID getTaskId() {
        return taskId;
    }

    public LocalDateTime getShownAt() {
        return shownAt;
    }

    public void setShownAt(LocalDateTime shownAt) {
        this.shownAt = shownAt;
    }
}
