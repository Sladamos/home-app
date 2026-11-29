package com.sladamos.activity.pool;

import com.sladamos.activity.pool.model.entity.PoolEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PoolRepository extends JpaRepository<PoolEntity, UUID> {

    Optional<PoolEntity> findByName(String poolName);
}
