package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "PatchSportRouteRequest")
public record PatchRouteRequest(String name, String region, Integer estimatedSeconds, String note, UUID trackId) {}
