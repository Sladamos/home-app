package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.RouteDetails;
import com.sladamos.sport.domain.trail.RouteId;

public record PutRouteCommand(RouteId id, RouteDetails details) {}
