package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.WeightDetails;
import com.sladamos.sport.domain.health.WeightId;

public record PutWeightCommand(WeightId id, WeightDetails details) {}
