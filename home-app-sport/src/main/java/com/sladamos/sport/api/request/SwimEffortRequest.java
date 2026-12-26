package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SportSwimEffortRequest")
public record SwimEffortRequest(Integer distance, Integer durationSeconds) {}
