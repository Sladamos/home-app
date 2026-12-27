package com.sladamos.sport.infrastructure.backup;

import java.time.Instant;
import java.util.List;

public record SportBackupDocument(
        int formatVersion,
        Instant createdAt,
        List<SwimBackupDocument> swims,
        List<WeightBackupDocument> weights,
        List<BloodPressureBackupDocument> bloodPressures,
        List<ExerciseBackupDocument> exercises,
        List<TrainingPlanBackupDocument> plans,
        List<WorkoutBackupDocument> workouts,
        List<TrackBackupDocument> tracks,
        List<RouteBackupDocument> routes,
        List<TripBackupDocument> trips,
        List<CruiseBackupDocument> cruises,
        String chessLogin) {}
