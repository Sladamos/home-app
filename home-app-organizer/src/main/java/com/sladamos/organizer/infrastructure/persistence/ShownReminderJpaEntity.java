package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "OrganizerShownReminder")
@Table(schema = "organizer", name = "shown_reminder")
public class ShownReminderJpaEntity {

    @Id
    @Column(name = "task_id")
    private UUID taskId;

    @Column(name = "shown_on", nullable = false)
    private LocalDate shownOn;

    protected ShownReminderJpaEntity() {}

    public ShownReminderJpaEntity(UUID taskId) {
        this.taskId = taskId;
    }

    public LocalDate getShownOn() {
        return shownOn;
    }

    public void setShownOn(LocalDate shownOn) {
        this.shownOn = shownOn;
    }
}
