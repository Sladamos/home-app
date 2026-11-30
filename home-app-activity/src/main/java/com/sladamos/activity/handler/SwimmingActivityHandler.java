package com.sladamos.activity.handler;

import com.sladamos.activity.model.ActivityObj;
import com.sladamos.activity.model.entity.ActivityEntity;
import com.sladamos.activity.model.entity.ActivityType;
import com.sladamos.activity.pool.PoolService;
import com.sladamos.activity.pool.model.entity.PoolSegmentEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SwimmingActivityHandler implements ActivityHandler {

    private final PoolService poolService;

    @Override
    public ActivityType supportedActivity() {
        return ActivityType.SWIMMING;
    }

    @Override
    public ActivityEntity handle(ActivityObj activity) {
        log.info(
                "Attaching existing pools for activity: [id: {}, activityType: {}, activityDate: {}]",
                activity.getId(),
                activity.getActivityType(),
                activity.getActivityDate());
        ActivityEntity entity = fromObj(activity);
        List<PoolSegmentEntity> segments = poolService.createPoolSegments(activity.getPoolSegments());
        segments.forEach(entity::addPoolSegment);
        return entity;
    }

    private ActivityEntity fromObj(ActivityObj activity) {
        var totalDistance = calculateTotalDistance(activity);
        return ActivityEntity.builder()
                .id(activity.getId())
                .activityType(activity.getActivityType())
                .activityDate(activity.getActivityDate())
                .team(activity.getTeam())
                .comment(activity.getComment())
                .location(activity.getLocation())
                .distanceM(totalDistance)
                .durationSeconds(activity.getDurationSeconds())
                .creationDate(activity.getCreationDate())
                .build();
    }

    private Integer calculateTotalDistance(ActivityObj activity) {
        int totalDistance = activity.getPoolSegments().stream()
                .mapToInt(segment -> Optional.ofNullable(segment.getPoolLength())
                        .map(length -> length * segment.getNumberOfPools())
                        .orElse(0))
                .sum();
        log.info(
                "Calculated total distance in meters for activity: [id: {}, totalDistance: {}]",
                activity.getId(),
                totalDistance);
        return totalDistance;
    }
}
