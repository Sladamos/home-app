package com.sladamos.activity.functions;

import com.sladamos.activity.model.ActivityObj;
import com.sladamos.activity.model.dto.GetActivityDetailsResponse;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class ActivityDetailsToResponseFunction implements Function<ActivityObj, GetActivityDetailsResponse> {
    @Override
    public GetActivityDetailsResponse apply(ActivityObj activity) {
        return GetActivityDetailsResponse.builder()
                .id(activity.getId())
                .activityType(Optional.ofNullable(activity.getActivityType())
                        .map(Enum::name)
                        .orElse(null))
                .comment(activity.getComment())
                .location(activity.getLocation())
                .routeName(activity.getRouteName())
                .encodedPolyline(activity.getEncodedPolyline())
                .durationSeconds(activity.getDurationSeconds())
                .distanceM(activity.getDistanceM())
                .elevationGain(activity.getElevationGain())
                .routePoints(activity.getRoutePoints())
                .team(activity.getTeam())
                .activityDate(activity.getActivityDate())
                .creationDate(activity.getCreationDate())
                .modificationDate(activity.getModificationDate())
                .pools(activity.getPoolSegments().stream()
                        .map(poolSegment -> GetActivityDetailsResponse.PoolSegment.builder()
                                .poolName(poolSegment.getPoolName())
                                .numberOfPools(poolSegment.getNumberOfPools())
                                .poolLength(poolSegment.getPoolLength())
                                .swimmingStyle(Optional.ofNullable(poolSegment.getSwimmingStyle())
                                        .map(Enum::name)
                                        .orElse(null))
                                .build())
                        .toList())
                .build();
    }
}
