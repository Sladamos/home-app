package com.sladamos.sport.domain.contents;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.ExercisesInUse;
import com.sladamos.sport.domain.gym.TrainingPlan;
import com.sladamos.sport.domain.gym.Workout;
import java.util.List;
import java.util.stream.Stream;

public record GymContents(List<Exercise> exercises, List<TrainingPlan> plans, List<Workout> workouts) {

    public GymContents {
        exercises = exercises == null ? List.of() : List.copyOf(exercises);
        plans = plans == null ? List.of() : List.copyOf(plans);
        workouts = workouts == null ? List.of() : List.copyOf(workouts);
        if (twoExercisesNamedAlike(exercises)
                || moreThanOneActive(plans)
                || unknownExercises(exercises, usedIn(plans, workouts))) {
            throw new InvalidSportValueException("sport.validation.contents");
        }
    }

    private boolean twoExercisesNamedAlike(List<Exercise> all) {
        return all.stream().anyMatch(exercise -> all.stream().anyMatch(exercise::takesTheNameOf));
    }

    private boolean moreThanOneActive(List<TrainingPlan> all) {
        return all.stream().filter(TrainingPlan::active).count() > 1;
    }

    private Stream<ExercisesInUse> usedIn(List<TrainingPlan> allPlans, List<Workout> allWorkouts) {
        Stream<ExercisesInUse> inPlans =
                allPlans.stream().map(plan -> plan.details().exercises());
        Stream<ExercisesInUse> inWorkouts =
                allWorkouts.stream().map(workout -> workout.details().exercisesInUse());
        return Stream.concat(inPlans, inWorkouts);
    }

    private boolean unknownExercises(List<Exercise> known, Stream<ExercisesInUse> used) {
        return used.anyMatch(exercises -> !exercises.allKnownIn(known));
    }
}
