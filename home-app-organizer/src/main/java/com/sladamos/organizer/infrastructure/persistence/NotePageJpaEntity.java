package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "OrganizerNotePage")
@Table(schema = "organizer", name = "note_page")
public class NotePageJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(name = "tree_position")
    private long position;

    @Column(name = "title")
    private String title;

    @Column(name = "pinned")
    private boolean pinned;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected NotePageJpaEntity() {}

    public NotePageJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public UUID getParentId() {
        return parentId;
    }

    public void setParentId(UUID parentId) {
        this.parentId = parentId;
    }

    public long getPosition() {
        return position;
    }

    public void setPosition(long position) {
        this.position = position;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
