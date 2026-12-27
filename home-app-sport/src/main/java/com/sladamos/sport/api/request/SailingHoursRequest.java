package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SportSailingHoursRequest")
public record SailingHoursRequest(Integer hours, Integer nightHours) {}
