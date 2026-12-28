package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.BloodPressureDetails;
import com.sladamos.sport.domain.health.BloodPressureId;

public record PutBloodPressureCommand(BloodPressureId id, BloodPressureDetails details) {}
