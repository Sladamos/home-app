package com.sladamos.book.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorJpaEntityRepository extends JpaRepository<AuthorJpaEntity, UUID> {

    List<AuthorJpaEntity> findAllByNameKeyIn(Collection<String> nameKeys);
}
