package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.checklist.ChecklistKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "OrganizerChecklist")
@Table(schema = "organizer", name = "checklist")
public class ChecklistJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind")
    private ChecklistKind kind;

    @Column(name = "archived_on")
    private LocalDate archivedOn;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected ChecklistJpaEntity() {}

    public ChecklistJpaEntity(UUID id) {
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

    public ChecklistKind getKind() {
        return kind;
    }

    public void setKind(ChecklistKind kind) {
        this.kind = kind;
    }

    public LocalDate getArchivedOn() {
        return archivedOn;
    }

    public void setArchivedOn(LocalDate archivedOn) {
        this.archivedOn = archivedOn;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
