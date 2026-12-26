package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.WeightChanges;
import com.sladamos.sport.domain.health.WeightId;

public record ChangeWeightCommand(WeightId id, WeightChanges changes) {}
