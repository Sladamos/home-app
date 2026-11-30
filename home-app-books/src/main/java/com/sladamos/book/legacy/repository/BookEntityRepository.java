package com.sladamos.book.legacy.repository;

import com.sladamos.book.legacy.model.BookEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BookEntityRepository extends JpaRepository<BookEntity, UUID> {

    @Override
    @EntityGraph(attributePaths = {"authors", "genres"})
    List<BookEntity> findAll();

    @Override
    @EntityGraph(attributePaths = {"authors", "genres"})
    Optional<BookEntity> findById(UUID id);

    List<BookEntity> findByAuthorsName(String authorName);

    List<BookEntity> findByGenresName(String genreName);
}
