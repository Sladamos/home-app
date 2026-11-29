package com.sladamos.activity.pool.model;

import com.sladamos.activity.pool.model.entity.PoolEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class PoolObj {
    private UUID id;
    private String name;
    private String location;
    private Integer defaultLength;

    public PoolObj(PoolEntity pool) {
        this.id = pool.getId();
        this.name = pool.getName();
        this.location = pool.getLocation();
        this.defaultLength = pool.getDefaultLength();
    }
}
