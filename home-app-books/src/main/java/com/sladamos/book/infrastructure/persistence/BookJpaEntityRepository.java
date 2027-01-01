package com.sladamos.book.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BookJpaEntityRepository extends JpaRepository<BookJpaEntity, UUID> {

    @EntityGraph(attributePaths = {"authors", "genres", "series"})
    Optional<BookJpaEntity> findWithAuthorsAndGenresById(UUID id);

    @EntityGraph(attributePaths = {"authors", "genres", "series"})
    List<BookJpaEntity> findAllBy();

    @EntityGraph(attributePaths = {"series"})
    List<BookJpaEntity> findAllByTrashedAtIsNull();

    @Query("SELECT b.id AS bookId, a.name AS name FROM BookJpaEntity b JOIN b.authors a WHERE b.trashedAt IS NULL")
    List<BookNameRow> findShelvedAuthorNames();

    @Query("SELECT b.id AS bookId, g.name AS name FROM BookJpaEntity b JOIN b.genres g WHERE b.trashedAt IS NULL")
    List<BookNameRow> findShelvedGenreNames();

    @EntityGraph(attributePaths = {"authors", "genres", "series"})
    List<BookJpaEntity> findAllByTrashedAtIsNotNull();

    @EntityGraph(attributePaths = {"authors", "genres", "series"})
    List<BookJpaEntity> findAllBySeriesId(UUID seriesId);

    @Query("SELECT b.series.id FROM BookJpaEntity b WHERE b.series IS NOT NULL AND b.trashedAt IS NULL")
    List<UUID> findAllSeriesIdsOfShelvedBooks();

    @EntityGraph(attributePaths = {"genres"})
    List<BookJpaEntity> findAllByGenresId(UUID genreId);

    List<BookJpaEntity> findAllByPublisher(String publisher);

    @Query("SELECT b.isbn FROM BookJpaEntity b WHERE b.isbn IS NOT NULL AND b.trashedAt IS NULL"
            + " AND b.copyStatus <> com.sladamos.book.domain.copy.CopyStatus.WISHLIST")
    List<String> findAllShelvedIsbns();

    @Query("SELECT b.title FROM BookJpaEntity b")
    List<String> findAllTitles();
}
