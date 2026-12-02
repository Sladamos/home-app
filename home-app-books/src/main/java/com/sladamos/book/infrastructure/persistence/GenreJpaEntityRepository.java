package com.sladamos.book.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GenreJpaEntityRepository extends JpaRepository<GenreJpaEntity, UUID> {

    List<GenreJpaEntity> findAllByNameKeyIn(Collection<String> nameKeys);

    @Query("SELECT g.name AS name, COUNT(b.id) AS books FROM BookJpaEntity b JOIN b.genres g"
            + " WHERE b.trashedAt IS NULL GROUP BY g.id, g.name")
    List<GenreUsage> findShelvedBookUsage();

    @Query("SELECT DISTINCT g.name FROM SeriesJpaEntity s JOIN s.genres g")
    List<String> findSeriesGenreNames();
}
