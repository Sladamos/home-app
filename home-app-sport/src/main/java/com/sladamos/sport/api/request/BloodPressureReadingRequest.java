package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SportBloodPressureReadingRequest")
public record BloodPressureReadingRequest(Integer systolic, Integer diastolic, Integer pulse) {}
