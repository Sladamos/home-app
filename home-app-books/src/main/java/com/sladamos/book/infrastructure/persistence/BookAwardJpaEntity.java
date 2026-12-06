package com.sladamos.book.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "book_award")
public class BookAwardJpaEntity {

    @Id
    @Column(name = "period", length = 7)
    private String period;

    @Column(name = "book_id", nullable = false)
    private UUID bookId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "authors", nullable = false, length = 1000)
    private String authors;

    @Column(name = "cover_color", nullable = false, length = 7)
    private String coverColor;

    @Column(name = "choice", nullable = false, length = 12)
    private String choice;

    protected BookAwardJpaEntity() {}

    public BookAwardJpaEntity(String period) {
        this.period = period;
    }

    public String getPeriod() {
        return period;
    }

    public UUID getBookId() {
        return bookId;
    }

    public void setBookId(UUID bookId) {
        this.bookId = bookId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthors() {
        return authors;
    }

    public void setAuthors(String authors) {
        this.authors = authors;
    }

    public String getCoverColor() {
        return coverColor;
    }

    public void setCoverColor(String coverColor) {
        this.coverColor = coverColor;
    }

    public String getChoice() {
        return choice;
    }

    public void setChoice(String choice) {
        this.choice = choice;
    }
}
