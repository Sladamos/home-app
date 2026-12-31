package com.sladamos.trips.application.cost;

import com.sladamos.trips.domain.cost.CostId;

public record ChangeCostCommand(CostId id, CostChanges changes) {}
