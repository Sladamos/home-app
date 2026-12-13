package com.sladamos.finance.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LimitSettingJpaEntityRepository extends JpaRepository<LimitSettingJpaEntity, Integer> {}
