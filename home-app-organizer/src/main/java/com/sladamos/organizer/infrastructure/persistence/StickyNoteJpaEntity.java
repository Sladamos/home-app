package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.note.NoteColour;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "OrganizerStickyNote")
@Table(schema = "organizer", name = "sticky_note")
public class StickyNoteJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "note_text")
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(name = "colour")
    private NoteColour colour;

    @Column(name = "position")
    private Long position;

    @Column(name = "added_on")
    private LocalDate addedOn;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected StickyNoteJpaEntity() {}

    public StickyNoteJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public NoteColour getColour() {
        return colour;
    }

    public void setColour(NoteColour colour) {
        this.colour = colour;
    }

    public Long getPosition() {
        return position;
    }

    public void setPosition(Long position) {
        this.position = position;
    }

    public LocalDate getAddedOn() {
        return addedOn;
    }

    public void setAddedOn(LocalDate addedOn) {
        this.addedOn = addedOn;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
