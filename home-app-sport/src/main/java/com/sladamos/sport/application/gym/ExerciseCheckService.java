package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.ExerciseId;
import com.sladamos.sport.domain.gym.ExerciseRepository;
import com.sladamos.sport.domain.gym.ExercisesInUse;
import com.sladamos.sport.domain.gym.TrainingPlanRepository;
import com.sladamos.sport.domain.gym.WorkoutRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExerciseCheckService {

    private final ExerciseRepository exerciseRepository;
    private final TrainingPlanRepository trainingPlanRepository;
    private final WorkoutRepository workoutRepository;

    public ExerciseCheckService(
            ExerciseRepository exerciseRepository,
            TrainingPlanRepository trainingPlanRepository,
            WorkoutRepository workoutRepository) {
        this.exerciseRepository = exerciseRepository;
        this.trainingPlanRepository = trainingPlanRepository;
        this.workoutRepository = workoutRepository;
    }

    public void ensureKnown(ExercisesInUse exercises) {
        List<Exercise> known = exerciseRepository.all();
        if (!exercises.allKnownIn(known)) {
            throw new SportRuleViolationException("sport.exercise.unknown");
        }
    }

    public boolean isUsed(ExerciseId id) {
        boolean inPlan = trainingPlanRepository.all().stream()
                .anyMatch(plan -> plan.details().exercises().contains(id));
        boolean inWorkout = workoutRepository.all().stream()
                .anyMatch(workout -> workout.details().exercisesInUse().contains(id));
        return inPlan || inWorkout;
    }
}
