package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity(name = "OrganizerShownWarrantyReminder")
@Table(schema = "organizer", name = "shown_warranty_reminder")
public class ShownWarrantyReminderJpaEntity {

    @Id
    @Column(name = "warranty_id")
    private UUID warrantyId;

    @Column(name = "shown_at")
    private LocalDateTime shownAt;

    protected ShownWarrantyReminderJpaEntity() {}

    public ShownWarrantyReminderJpaEntity(UUID warrantyId) {
        this.warrantyId = warrantyId;
    }

    public UUID getWarrantyId() {
        return warrantyId;
    }

    public LocalDateTime getShownAt() {
        return shownAt;
    }

    public void setShownAt(LocalDateTime shownAt) {
        this.shownAt = shownAt;
    }
}
