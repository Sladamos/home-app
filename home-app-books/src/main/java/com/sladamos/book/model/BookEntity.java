package com.sladamos.book.model;

import com.sladamos.book.validators.BorrowedByRequired;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@BorrowedByRequired(message = "book.validation.borrowedBy")
@Table(name = "BOOK")
public class BookEntity {

    public static final int MAX_RATING = 5;

    public static final int MIN_RATING = 0;

    public static final int MIN_NUMBER_OF_AUTHORS = 1;

    public static final int MIN_NUMBER_OF_GENRES = 0;

    public static final int MAX_DESCRIPTION_SIZE = 300;

    public static final int MAX_COVER_WIDTH = 200;

    public static final int MAX_COVER_HEIGHT = 300;

    @Id
    private UUID id;

    @CreationTimestamp
    @Column(name = "creation_date", nullable = false, updatable = false)
    private LocalDateTime creationDate;

    @UpdateTimestamp
    @Column(name = "modification_date", nullable = false)
    private LocalDateTime modificationDate;

    @NotBlank(message = "book.validation.title")
    private String title;

    @Pattern(regexp = "(\\d{10}|\\d{13})?", message = "book.validation.isbn")
    private String isbn;

    @Size(max = MAX_DESCRIPTION_SIZE, message = "book.validation.description")
    private String description;

    private String publisher;

    private String borrowedBy;

    @PositiveOrZero(message = "book.validation.pages")
    private Integer pages;

    @Min(value = MIN_RATING, message = "book.validation.rating.min")
    @Max(value = MAX_RATING, message = "book.validation.rating.max")
    private Integer rating;

    @Lob
    private byte[] coverImage;

    private boolean favorite;

    @PastOrPresent(message = "book.validation.readDate")
    private LocalDate readDate;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "book.validation.status")
    @Column(nullable = false)
    private BookStatus status;

    @Valid
    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "book_author",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    @Size(min = MIN_NUMBER_OF_AUTHORS, message = "book.validation.authors.min")
    private Set<AuthorEntity> authors;

    @Valid
    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "book_genre",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<GenreEntity> genres;

    public BookEntity() {}

    private BookEntity(Builder builder) {
        this.id = builder.id;
        this.creationDate = builder.creationDate;
        this.modificationDate = builder.modificationDate;
        this.title = builder.title;
        this.isbn = builder.isbn;
        this.description = builder.description;
        this.publisher = builder.publisher;
        this.borrowedBy = builder.borrowedBy;
        this.pages = builder.pages;
        this.rating = builder.rating;
        this.coverImage = builder.coverImage;
        this.favorite = builder.favorite;
        this.readDate = builder.readDate;
        this.status = builder.status;
        this.authors = builder.authors;
        this.genres = builder.genres;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .creationDate(creationDate)
                .modificationDate(modificationDate)
                .title(title)
                .isbn(isbn)
                .description(description)
                .publisher(publisher)
                .borrowedBy(borrowedBy)
                .pages(pages)
                .rating(rating)
                .coverImage(coverImage)
                .favorite(favorite)
                .readDate(readDate)
                .status(status)
                .authors(authors)
                .genres(genres);
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LocalDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDateTime creationDate) {
        this.creationDate = creationDate;
    }

    public LocalDateTime getModificationDate() {
        return modificationDate;
    }

    public void setModificationDate(LocalDateTime modificationDate) {
        this.modificationDate = modificationDate;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getBorrowedBy() {
        return borrowedBy;
    }

    public void setBorrowedBy(String borrowedBy) {
        this.borrowedBy = borrowedBy;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public byte[] getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(byte[] coverImage) {
        this.coverImage = coverImage;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }

    public LocalDate getReadDate() {
        return readDate;
    }

    public void setReadDate(LocalDate readDate) {
        this.readDate = readDate;
    }

    public BookStatus getStatus() {
        return status;
    }

    public void setStatus(BookStatus status) {
        this.status = status;
    }

    public Set<AuthorEntity> getAuthors() {
        return authors;
    }

    public void setAuthors(Set<AuthorEntity> authors) {
        this.authors = authors;
    }

    public Set<GenreEntity> getGenres() {
        return genres;
    }

    public void setGenres(Set<GenreEntity> genres) {
        this.genres = genres;
    }

    public void replace(BookEntity book) {
        this.title = book.getTitle();
        this.isbn = book.getIsbn();
        this.description = book.getDescription();
        this.publisher = book.getPublisher();
        this.borrowedBy = book.getBorrowedBy();
        this.pages = book.getPages();
        this.rating = book.getRating();
        this.favorite = book.isFavorite();
        this.readDate = book.getReadDate();
        this.status = book.getStatus();
        this.coverImage = book.getCoverImage();
        this.modificationDate = book.getModificationDate();
        if (this.authors != null) {
            this.authors.clear();
            this.authors.addAll(book.getAuthors());
        } else {
            this.authors = book.getAuthors();
        }
        if (this.genres != null) {
            this.genres.clear();
            this.genres.addAll(book.getGenres());
        } else {
            this.genres = book.getGenres();
        }
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BookEntity that && id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "BookEntity[id=" + id + ", title=" + title + ", status=" + status + "]";
    }

    public static final class Builder {
        private UUID id;
        private LocalDateTime creationDate;
        private LocalDateTime modificationDate;
        private String title;
        private String isbn;
        private String description;
        private String publisher;
        private String borrowedBy;
        private Integer pages;
        private Integer rating;
        private byte[] coverImage;
        private boolean favorite;
        private LocalDate readDate;
        private BookStatus status;
        private Set<AuthorEntity> authors;
        private Set<GenreEntity> genres;

        private Builder() {}

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder creationDate(LocalDateTime creationDate) {
            this.creationDate = creationDate;
            return this;
        }

        public Builder modificationDate(LocalDateTime modificationDate) {
            this.modificationDate = modificationDate;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder isbn(String isbn) {
            this.isbn = isbn;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder publisher(String publisher) {
            this.publisher = publisher;
            return this;
        }

        public Builder borrowedBy(String borrowedBy) {
            this.borrowedBy = borrowedBy;
            return this;
        }

        public Builder pages(Integer pages) {
            this.pages = pages;
            return this;
        }

        public Builder rating(Integer rating) {
            this.rating = rating;
            return this;
        }

        public Builder coverImage(byte[] coverImage) {
            this.coverImage = coverImage;
            return this;
        }

        public Builder favorite(boolean favorite) {
            this.favorite = favorite;
            return this;
        }

        public Builder readDate(LocalDate readDate) {
            this.readDate = readDate;
            return this;
        }

        public Builder status(BookStatus status) {
            this.status = status;
            return this;
        }

        public Builder authors(Set<AuthorEntity> authors) {
            this.authors = authors;
            return this;
        }

        public Builder genres(Set<GenreEntity> genres) {
            this.genres = genres;
            return this;
        }

        public BookEntity build() {
            return new BookEntity(this);
        }
    }
}
