package com.sladamos.activity.pool;

import com.sladamos.activity.pool.model.PoolObj;
import com.sladamos.activity.pool.model.PoolSegmentObj;
import com.sladamos.activity.pool.model.entity.PoolSegmentEntity;

import java.util.List;

public interface PoolService {
    List<PoolObj> getAllPools();

    List<PoolSegmentEntity> createPoolSegments(List<PoolSegmentObj> segments);
}
