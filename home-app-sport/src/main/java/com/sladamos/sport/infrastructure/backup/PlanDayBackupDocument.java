package com.sladamos.sport.infrastructure.backup;

import java.time.DayOfWeek;
import java.util.List;

public record PlanDayBackupDocument(String name, DayOfWeek weekday, List<PlanExerciseBackupDocument> exercises) {}
