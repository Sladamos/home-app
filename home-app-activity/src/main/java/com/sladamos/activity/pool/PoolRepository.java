package com.sladamos.activity.pool;

import com.sladamos.activity.pool.model.entity.PoolEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PoolRepository extends JpaRepository<PoolEntity, UUID> {

    Optional<PoolEntity> findByName(String poolName);
}
