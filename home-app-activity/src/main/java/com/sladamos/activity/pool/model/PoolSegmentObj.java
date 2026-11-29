package com.sladamos.activity.pool.model;

import com.sladamos.activity.pool.model.entity.PoolSegmentEntity;
import com.sladamos.activity.pool.model.entity.SwimmingStyle;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class PoolSegmentObj {
    private String poolName;
    private Integer numberOfPools;
    private Integer poolLength;
    private String poolLocation;
    private SwimmingStyle swimmingStyle;

    public PoolSegmentObj(PoolSegmentEntity entity) {
        this.poolName = entity.getPool().getName();
        this.poolLocation = entity.getPool().getLocation();
        this.numberOfPools = entity.getNumberOfPools();
        this.poolLength = entity.getPoolLength();
        this.swimmingStyle = entity.getSwimmingStyle();
    }
}
