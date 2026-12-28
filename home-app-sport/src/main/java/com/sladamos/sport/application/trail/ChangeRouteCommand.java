package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.RouteChanges;
import com.sladamos.sport.domain.trail.RouteId;

public record ChangeRouteCommand(RouteId id, RouteChanges changes) {}
