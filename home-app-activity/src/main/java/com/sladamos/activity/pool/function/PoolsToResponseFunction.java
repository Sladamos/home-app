package com.sladamos.activity.pool.function;

import com.sladamos.activity.pool.model.PoolObj;
import com.sladamos.activity.pool.model.dto.GetPoolsResponse;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class PoolsToResponseFunction implements Function<List<PoolObj>, GetPoolsResponse> {
    @Override
    public GetPoolsResponse apply(List<PoolObj> pools) {
        return GetPoolsResponse.builder()
                .pools(pools.stream()
                        .map(pool -> GetPoolsResponse.Pool.builder()
                                .id(pool.getId())
                                .name(pool.getName())
                                .defaultLength(pool.getDefaultLength())
                                .build())
                        .toList())
                .build();
    }
}
