package com.sladamos.book.legacy.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public class BookEntityBuilder {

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

    public BookEntityBuilder id(UUID id) {
        this.id = id;
        return this;
    }

    public BookEntityBuilder creationDate(LocalDateTime creationDate) {
        this.creationDate = creationDate;
        return this;
    }

    public BookEntityBuilder modificationDate(LocalDateTime modificationDate) {
        this.modificationDate = modificationDate;
        return this;
    }

    public BookEntityBuilder title(String title) {
        this.title = title;
        return this;
    }

    public BookEntityBuilder isbn(String isbn) {
        this.isbn = isbn;
        return this;
    }

    public BookEntityBuilder description(String description) {
        this.description = description;
        return this;
    }

    public BookEntityBuilder publisher(String publisher) {
        this.publisher = publisher;
        return this;
    }

    public BookEntityBuilder borrowedBy(String borrowedBy) {
        this.borrowedBy = borrowedBy;
        return this;
    }

    public BookEntityBuilder pages(Integer pages) {
        this.pages = pages;
        return this;
    }

    public BookEntityBuilder rating(Integer rating) {
        this.rating = rating;
        return this;
    }

    public BookEntityBuilder coverImage(byte[] coverImage) {
        this.coverImage = coverImage;
        return this;
    }

    public BookEntityBuilder favorite(boolean favorite) {
        this.favorite = favorite;
        return this;
    }

    public BookEntityBuilder readDate(LocalDate readDate) {
        this.readDate = readDate;
        return this;
    }

    public BookEntityBuilder status(BookStatus status) {
        this.status = status;
        return this;
    }

    public BookEntityBuilder authors(Set<AuthorEntity> authors) {
        this.authors = authors;
        return this;
    }

    public BookEntityBuilder genres(Set<GenreEntity> genres) {
        this.genres = genres;
        return this;
    }

    public BookEntity build() {
        BookEntity book = new BookEntity();
        book.setId(id);
        book.setCreationDate(creationDate);
        book.setModificationDate(modificationDate);
        book.setTitle(title);
        book.setIsbn(isbn);
        book.setDescription(description);
        book.setPublisher(publisher);
        book.setBorrowedBy(borrowedBy);
        book.setPages(pages);
        book.setRating(rating);
        book.setCoverImage(coverImage);
        book.setFavorite(favorite);
        book.setReadDate(readDate);
        book.setStatus(status);
        book.setAuthors(authors);
        book.setGenres(genres);
        return book;
    }
}
