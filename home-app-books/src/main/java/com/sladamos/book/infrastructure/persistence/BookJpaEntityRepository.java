package com.sladamos.book.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BookJpaEntityRepository extends JpaRepository<BookJpaEntity, UUID> {

    @EntityGraph(attributePaths = {"authors", "genres"})
    Optional<BookJpaEntity> findWithAuthorsAndGenresById(UUID id);

    @EntityGraph(attributePaths = {"authors", "genres"})
    List<BookJpaEntity> findAllBy();

    @EntityGraph(attributePaths = {"authors", "genres"})
    List<BookJpaEntity> findAllByTrashedAtIsNull();

    @EntityGraph(attributePaths = {"authors", "genres"})
    List<BookJpaEntity> findAllByTrashedAtIsNotNull();

    @Query("SELECT b.title FROM BookJpaEntity b")
    List<String> findAllTitles();
}
