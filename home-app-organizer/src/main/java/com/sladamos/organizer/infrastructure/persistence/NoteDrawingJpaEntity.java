package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "OrganizerNoteDrawing")
@Table(schema = "organizer", name = "note_drawing")
public class NoteDrawingJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "added_on")
    private LocalDate addedOn;

    protected NoteDrawingJpaEntity() {}

    public NoteDrawingJpaEntity(UUID id, LocalDate addedOn) {
        this.id = id;
        this.addedOn = addedOn;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getAddedOn() {
        return addedOn;
    }
}
