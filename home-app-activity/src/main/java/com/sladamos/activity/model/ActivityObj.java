package com.sladamos.activity.model;

import com.sladamos.activity.model.entity.ActivityEntity;
import com.sladamos.activity.model.entity.ActivityType;
import com.sladamos.activity.pool.model.PoolSegmentObj;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class ActivityObj {
    private UUID id;
    private ActivityType activityType;
    private LocalDate activityDate;
    private List<String> team;
    private String comment;
    private String location;
    private Integer distanceM;
    private Integer durationSeconds;
    private List<PoolSegmentObj> poolSegments = new ArrayList<>();
    private String routeName;
    private Integer elevationGain;
    private String encodedPolyline;
    private List<String> routePoints;
    private LocalDateTime creationDate;
    private LocalDateTime modificationDate;

    public ActivityObj(ActivityEntity entity) {
        this.id = entity.getId();
        this.activityType = entity.getActivityType();
        this.activityDate = entity.getActivityDate();
        this.team = entity.getTeam();
        this.comment = entity.getComment();
        this.location = entity.getLocation();
        this.distanceM = entity.getDistanceM();
        this.durationSeconds = entity.getDurationSeconds();
        this.routePoints = entity.getRoutePoints();
        this.routeName = entity.getRouteName();
        this.elevationGain = entity.getElevationGain();
        this.encodedPolyline = entity.getEncodedPolyline();
        this.creationDate = entity.getCreationDate();
        this.modificationDate = entity.getModificationDate();
        this.poolSegments = entity.getPoolSegments().stream()
                .map(PoolSegmentObj::new)
                .toList();
    }
}
