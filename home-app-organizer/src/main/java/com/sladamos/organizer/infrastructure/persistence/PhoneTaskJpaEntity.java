package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity(name = "OrganizerPhoneTask")
@Table(schema = "organizer", name = "phone_task")
public class PhoneTaskJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "written_text", nullable = false, length = 300)
    private String writtenText;

    @Column(nullable = false, length = 3000)
    private String description;

    @Column(name = "written_at", nullable = false)
    private LocalDateTime writtenAt;

    protected PhoneTaskJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public String getWrittenText() {
        return writtenText;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getWrittenAt() {
        return writtenAt;
    }
}
