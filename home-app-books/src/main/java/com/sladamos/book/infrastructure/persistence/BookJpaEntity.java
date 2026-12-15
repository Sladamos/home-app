package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.SeriesSlot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "book")
@EntityListeners(AuditingEntityListener.class)
public class BookJpaEntity {

    @Id
    private UUID id;

    @Column(name = "title", nullable = false)
    private String title;

    @ManyToMany
    @JoinTable(
            name = "book_author",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    private Set<AuthorJpaEntity> authors = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "book_genre",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<GenreJpaEntity> genres = new HashSet<>();

    @Column(name = "isbn")
    private String isbn;

    @Column(name = "description", length = 300)
    private String description;

    @Column(name = "publisher")
    private String publisher;

    @Column(name = "pages")
    private Integer pageCount;

    @Column(name = "rating")
    private Integer rating;

    @Column(name = "favorite", nullable = false)
    private boolean favorite;

    @Column(name = "cover_color", nullable = false, length = 7)
    private String coverColor;

    @Enumerated(EnumType.STRING)
    @Column(name = "authorship", nullable = false)
    private Authorship authorship;

    @Column(name = "publication_year")
    private Integer publicationYear;

    @Column(name = "publication_date")
    private LocalDate publicationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "binding")
    private Binding binding;

    @Column(name = "language_code")
    private String languageCode;

    @Column(name = "film_cover", nullable = false)
    private boolean filmCover;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private SeriesJpaEntity series;

    @Enumerated(EnumType.STRING)
    @Column(name = "series_slot", length = 24)
    private SeriesSlot seriesSlot;

    @Column(name = "series_part")
    private Integer seriesPart;

    @Column(name = "series_order")
    private Integer seriesOrder;

    @Column(name = "volume_number")
    private Integer volumeNumber;

    @Column(name = "volume_count")
    private Integer volumeCount;

    @Column(name = "cover_id")
    private UUID coverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "copy_status", nullable = false)
    private CopyStatus copyStatus;

    @Column(name = "copy_person")
    private String copyPerson;

    @Column(name = "copy_since")
    private LocalDate copySince;

    @Enumerated(EnumType.STRING)
    @Column(name = "reading_status", nullable = false)
    private ReadingStatus readingStatus;

    @Column(name = "read_date")
    private LocalDate readOn;

    @Column(name = "trashed_at")
    private Instant trashedAt;

    @CreatedDate
    @Column(name = "creation_date", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "modification_date")
    private LocalDateTime modifiedAt;

    protected BookJpaEntity() {}

    public BookJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Set<AuthorJpaEntity> getAuthors() {
        return authors;
    }

    public void setAuthors(Set<AuthorJpaEntity> authors) {
        this.authors = authors;
    }

    public Set<GenreJpaEntity> getGenres() {
        return genres;
    }

    public void setGenres(Set<GenreJpaEntity> genres) {
        this.genres = genres;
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

    public Integer getPageCount() {
        return pageCount;
    }

    public void setPageCount(Integer pageCount) {
        this.pageCount = pageCount;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }

    public UUID getCoverId() {
        return coverId;
    }

    public void setCoverId(UUID coverId) {
        this.coverId = coverId;
    }

    public CopyStatus getCopyStatus() {
        return copyStatus;
    }

    public void setCopyStatus(CopyStatus copyStatus) {
        this.copyStatus = copyStatus;
    }

    public String getCopyPerson() {
        return copyPerson;
    }

    public void setCopyPerson(String copyPerson) {
        this.copyPerson = copyPerson;
    }

    public LocalDate getCopySince() {
        return copySince;
    }

    public void setCopySince(LocalDate copySince) {
        this.copySince = copySince;
    }

    public ReadingStatus getReadingStatus() {
        return readingStatus;
    }

    public void setReadingStatus(ReadingStatus readingStatus) {
        this.readingStatus = readingStatus;
    }

    public LocalDate getReadOn() {
        return readOn;
    }

    public void setReadOn(LocalDate readOn) {
        this.readOn = readOn;
    }

    public Instant getTrashedAt() {
        return trashedAt;
    }

    public void setTrashedAt(Instant trashedAt) {
        this.trashedAt = trashedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getModifiedAt() {
        return modifiedAt;
    }

    public String getCoverColor() {
        return coverColor;
    }

    public void setCoverColor(String coverColor) {
        this.coverColor = coverColor;
    }

    public SeriesJpaEntity getSeries() {
        return series;
    }

    public void setSeries(SeriesJpaEntity series) {
        this.series = series;
    }

    public SeriesSlot getSeriesSlot() {
        return seriesSlot;
    }

    public void setSeriesSlot(SeriesSlot seriesSlot) {
        this.seriesSlot = seriesSlot;
    }

    public Integer getSeriesPart() {
        return seriesPart;
    }

    public void setSeriesPart(Integer seriesPart) {
        this.seriesPart = seriesPart;
    }

    public Integer getSeriesOrder() {
        return seriesOrder;
    }

    public void setSeriesOrder(Integer seriesOrder) {
        this.seriesOrder = seriesOrder;
    }

    public Integer getVolumeNumber() {
        return volumeNumber;
    }

    public void setVolumeNumber(Integer volumeNumber) {
        this.volumeNumber = volumeNumber;
    }

    public Integer getVolumeCount() {
        return volumeCount;
    }

    public void setVolumeCount(Integer volumeCount) {
        this.volumeCount = volumeCount;
    }

    public Authorship getAuthorship() {
        return authorship;
    }

    public void setAuthorship(Authorship authorship) {
        this.authorship = authorship;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public LocalDate getPublicationDate() {
        return publicationDate;
    }

    public void setPublicationDate(LocalDate publicationDate) {
        this.publicationDate = publicationDate;
    }

    public Binding getBinding() {
        return binding;
    }

    public void setBinding(Binding binding) {
        this.binding = binding;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public boolean isFilmCover() {
        return filmCover;
    }

    public void setFilmCover(boolean filmCover) {
        this.filmCover = filmCover;
    }
}
