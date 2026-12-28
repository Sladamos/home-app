package com.sladamos.sport.infrastructure.backup;

import java.util.List;
import java.util.UUID;

public record TrainingPlanBackupDocument(UUID id, String name, boolean active, List<PlanDayBackupDocument> days) {}
