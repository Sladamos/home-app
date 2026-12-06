package com.sladamos.book.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReadingChallengeJpaEntityRepository extends JpaRepository<ReadingChallengeJpaEntity, Integer> {}
