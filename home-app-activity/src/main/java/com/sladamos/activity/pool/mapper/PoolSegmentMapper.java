package com.sladamos.activity.pool.mapper;

import com.sladamos.activity.model.dto.PatchActivityRequest;
import com.sladamos.activity.model.dto.PutActivityRequest;
import com.sladamos.activity.pool.model.PoolSegmentObj;
import com.sladamos.activity.pool.model.entity.SwimmingStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.NonNull;
import org.springframework.stereotype.Component;

@Component
public class PoolSegmentMapper {

    public List<PoolSegmentObj> toPatchPoolSegments(List<PatchActivityRequest.PoolSegmentDto> pools) {
        if (pools == null) return new ArrayList<>();
        return pools.stream()
                .map(dto -> createPoolSegmentObj(
                        dto.getNumberOfPools(),
                        dto.getDefaultLength(),
                        dto.getSwimmingStyle(),
                        dto.getPoolName(),
                        dto.getLocation()))
                .collect(Collectors.toList());
    }

    public List<PoolSegmentObj> toPutPoolSegments(List<PutActivityRequest.PoolSegmentDto> pools) {
        if (pools == null) return new ArrayList<>();
        return pools.stream()
                .map(dto -> createPoolSegmentObj(
                        dto.getNumberOfPools(),
                        dto.getDefaultLength(),
                        dto.getSwimmingStyle(),
                        dto.getPoolName(),
                        dto.getLocation()))
                .collect(Collectors.toList());
    }

    private static @NonNull PoolSegmentObj createPoolSegmentObj(
            Integer numberOfPools, Integer defaultLength, String swimmingStyle, String poolName, String location) {
        SwimmingStyle selectedSwimmingStyle =
                Optional.ofNullable(swimmingStyle).map(SwimmingStyle::valueOf).orElse(SwimmingStyle.FREESTYLE);
        return PoolSegmentObj.builder()
                .poolName(poolName)
                .numberOfPools(numberOfPools)
                .poolLength(defaultLength)
                .swimmingStyle(selectedSwimmingStyle)
                .poolLocation(location)
                .build();
    }
}
