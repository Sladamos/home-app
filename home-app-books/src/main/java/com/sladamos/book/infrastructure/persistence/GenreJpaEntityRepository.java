package com.sladamos.book.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GenreJpaEntityRepository extends JpaRepository<GenreJpaEntity, UUID> {

    List<GenreJpaEntity> findAllByNameKeyIn(Collection<String> nameKeys);

    Optional<GenreJpaEntity> findByNameKey(String nameKey);

    List<GenreJpaEntity> findAllByReadingFactorIsNotNull();

    @Query("SELECT g.id AS id, g.name AS name, g.readingFactor AS readingFactor,"
            + " SUM(CASE WHEN b.trashedAt IS NULL THEN 1 ELSE 0 END) AS books"
            + " FROM BookJpaEntity b JOIN b.genres g GROUP BY g.id, g.name, g.readingFactor")
    List<GenreUsage> findBookUsage();

    @Query("SELECT DISTINCT g FROM SeriesJpaEntity s JOIN s.genres g")
    List<GenreJpaEntity> findSeriesGenres();
}
