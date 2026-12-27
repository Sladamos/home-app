package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrackHeights;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrailRouting;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SportTrailRoutingService {

    private final TrailRouting trailRouting;
    private final TrackHeights trackHeights;
    private final TrailViewMapper trailViewMapper;

    public SportTrailRoutingService(
            TrailRouting trailRouting, TrackHeights trackHeights, TrailViewMapper trailViewMapper) {
        this.trailRouting = trailRouting;
        this.trackHeights = trackHeights;
        this.trailViewMapper = trailViewMapper;
    }

    public List<TrackPointView> along(RouteAlongCommand command) {
        TrackLine routed = trailRouting.along(command.kind(), command.waypoints());
        TrackLine line = routed.lacksHeights() ? trackHeights.filled(routed) : routed;
        return trailViewMapper.pointViewsOf(line);
    }

    public List<TrackPointView> heights(TrackLine line) {
        TrackLine filled = trackHeights.filled(line);
        return trailViewMapper.pointViewsOf(filled);
    }
}
