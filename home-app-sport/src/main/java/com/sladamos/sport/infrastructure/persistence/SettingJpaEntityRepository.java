package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingJpaEntityRepository extends JpaRepository<SettingJpaEntity, String> {

    List<SettingJpaEntity> findByNameStartingWith(String prefix);
}
