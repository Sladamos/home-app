package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.BloodPressureChanges;
import com.sladamos.sport.domain.health.BloodPressureId;

public record ChangeBloodPressureCommand(BloodPressureId id, BloodPressureChanges changes) {}
