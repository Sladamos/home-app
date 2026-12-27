package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.contents.GymContents;
import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.ExerciseRepository;
import com.sladamos.sport.domain.gym.TrainingPlan;
import com.sladamos.sport.domain.gym.TrainingPlanRepository;
import com.sladamos.sport.domain.gym.Workout;
import com.sladamos.sport.domain.gym.WorkoutRepository;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GymRepositories {

    private final ExerciseRepository exerciseRepository;
    private final TrainingPlanRepository trainingPlanRepository;
    private final WorkoutRepository workoutRepository;

    public GymRepositories(
            ExerciseRepository exerciseRepository,
            TrainingPlanRepository trainingPlanRepository,
            WorkoutRepository workoutRepository) {
        this.exerciseRepository = exerciseRepository;
        this.trainingPlanRepository = trainingPlanRepository;
        this.workoutRepository = workoutRepository;
    }

    public GymContents current() {
        List<Exercise> exercises = exerciseRepository.all();
        List<TrainingPlan> plans = trainingPlanRepository.all();
        List<Workout> workouts = workoutRepository.all();
        return new GymContents(exercises, plans, workouts);
    }

    public void saveAll(GymContents gym) {
        gym.exercises().forEach(exerciseRepository::save);
        gym.plans().forEach(trainingPlanRepository::save);
        gym.workouts().forEach(workoutRepository::save);
    }
}
