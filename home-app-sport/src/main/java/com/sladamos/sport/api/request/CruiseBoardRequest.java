package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.sailing.CrewRole;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCruiseBoardRequest",
        requiredProperties = {"role"})
public record CruiseBoardRequest(String yacht, CrewRole role, String skipper, String crew) {}
