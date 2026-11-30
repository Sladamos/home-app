package com.sladamos.activity.functions;

import com.sladamos.activity.model.ActivityObj;
import com.sladamos.activity.model.dto.PatchActivityRequest;
import com.sladamos.activity.model.entity.ActivityType;
import com.sladamos.activity.pool.mapper.PoolSegmentMapper;
import java.util.Optional;
import java.util.function.BiFunction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RequestToUpdateActivityFunction implements BiFunction<ActivityObj, PatchActivityRequest, ActivityObj> {

    private final PoolSegmentMapper poolSegmentMapper;

    @Override
    public ActivityObj apply(ActivityObj obj, PatchActivityRequest patchActivityRequest) {
        return ActivityObj.builder()
                .id(obj.getId())
                .comment(Optional.ofNullable(patchActivityRequest.getComment()).orElse(obj.getComment()))
                .location(
                        Optional.ofNullable(patchActivityRequest.getLocation()).orElse(obj.getLocation()))
                .routeName(
                        Optional.ofNullable(patchActivityRequest.getRouteName()).orElse(obj.getRouteName()))
                .encodedPolyline(Optional.ofNullable(patchActivityRequest.getEncodedPolyline())
                        .orElse(obj.getEncodedPolyline()))
                .durationSeconds(Optional.ofNullable(patchActivityRequest.getDurationSeconds())
                        .orElse(obj.getDurationSeconds()))
                .distanceM(
                        Optional.ofNullable(patchActivityRequest.getDistanceM()).orElse(obj.getDistanceM()))
                .elevationGain(Optional.ofNullable(patchActivityRequest.getElevationGain())
                        .orElse(obj.getElevationGain()))
                .routePoints(Optional.ofNullable(patchActivityRequest.getRoutePoints())
                        .orElse(obj.getRoutePoints()))
                .team(Optional.ofNullable(patchActivityRequest.getTeam()).orElse(obj.getTeam()))
                .activityDate(Optional.ofNullable(patchActivityRequest.getActivityDate())
                        .orElse(obj.getActivityDate()))
                .activityType(Optional.ofNullable(patchActivityRequest.getActivityType())
                        .map(ActivityType::valueOf)
                        .orElse(obj.getActivityType()))
                .poolSegments(poolSegmentMapper.toPatchPoolSegments(patchActivityRequest.getPools()))
                .build();
    }
}
