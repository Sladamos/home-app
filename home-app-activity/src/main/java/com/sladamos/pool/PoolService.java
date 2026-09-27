package com.sladamos.pool;

import com.sladamos.pool.model.PoolObj;
import com.sladamos.pool.model.PoolSegmentObj;
import com.sladamos.pool.model.entity.PoolSegmentEntity;

import java.util.List;

public interface PoolService {
    List<PoolObj> getAllPools();

    List<PoolSegmentEntity> createPoolSegments(List<PoolSegmentObj> segments);
}
