package com.sladamos.book.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenreJpaEntityRepository extends JpaRepository<GenreJpaEntity, UUID> {

    List<GenreJpaEntity> findAllByNameKeyIn(Collection<String> nameKeys);
}
