package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity(name = "OrganizerNotePageContent")
@Table(schema = "organizer", name = "note_page_content")
public class NotePageContentJpaEntity {

    @Id
    @Column(name = "page_id")
    private UUID pageId;

    @Column(name = "document")
    private String document;

    @Column(name = "plain_text")
    private String plainText;

    @Column(name = "revision")
    private long revision;

    protected NotePageContentJpaEntity() {}

    public NotePageContentJpaEntity(UUID pageId) {
        this.pageId = pageId;
    }

    public UUID getPageId() {
        return pageId;
    }

    public String getDocument() {
        return document;
    }

    public void setDocument(String document) {
        this.document = document;
    }

    public String getPlainText() {
        return plainText;
    }

    public void setPlainText(String plainText) {
        this.plainText = plainText;
    }

    public long getRevision() {
        return revision;
    }

    public void setRevision(long revision) {
        this.revision = revision;
    }
}
