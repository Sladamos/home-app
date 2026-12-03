package com.sladamos.book.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeriesJpaEntityRepository extends JpaRepository<SeriesJpaEntity, UUID> {

    @EntityGraph(attributePaths = {"genres"})
    Optional<SeriesJpaEntity> findWithGenresById(UUID id);

    @EntityGraph(attributePaths = {"genres"})
    Optional<SeriesJpaEntity> findByNameKey(String nameKey);

    @EntityGraph(attributePaths = {"genres"})
    List<SeriesJpaEntity> findAllBy();

    @EntityGraph(attributePaths = {"genres"})
    List<SeriesJpaEntity> findAllByGenresId(UUID genreId);
}
