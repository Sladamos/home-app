package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.PlanDay;
import com.sladamos.sport.domain.gym.PlanExercise;
import com.sladamos.sport.domain.gym.PlanTarget;
import com.sladamos.sport.domain.gym.TrainingPlan;
import com.sladamos.sport.domain.gym.Workout;
import com.sladamos.sport.domain.gym.WorkoutDetails;
import com.sladamos.sport.domain.gym.WorkoutExercise;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GymViewMapper {

    public ExerciseView exerciseViewOf(Exercise exercise) {
        return new ExerciseView(
                exercise.id().value(),
                exercise.details().name(),
                exercise.details().kind());
    }

    public TrainingPlanView planViewOf(TrainingPlan plan) {
        List<PlanDayView> days =
                plan.details().days().stream().map(this::dayViewOf).toList();
        return new TrainingPlanView(plan.id().value(), plan.details().name(), plan.active(), days);
    }

    public WorkoutView workoutViewOf(Workout workout) {
        WorkoutDetails details = workout.details();
        return new WorkoutView(
                workout.id().value(),
                details.day(),
                details.name(),
                details.durationSeconds().orElse(null),
                details.note(),
                exerciseViewsOf(details));
    }

    public TrashedWorkoutView trashedWorkoutViewOf(Workout workout) {
        WorkoutDetails details = workout.details();
        TrashMark trash = workout.trash();
        return new TrashedWorkoutView(
                workout.id().value(),
                details.day(),
                details.name(),
                exerciseViewsOf(details),
                trash.trashedOn().orElseThrow(),
                trash.purgedOn().orElseThrow());
    }

    private List<WorkoutExerciseView> exerciseViewsOf(WorkoutDetails details) {
        return details.exercises().stream().map(this::workoutExerciseViewOf).toList();
    }

    private WorkoutExerciseView workoutExerciseViewOf(WorkoutExercise exercise) {
        List<WorkoutSetView> sets = exercise.sets().stream()
                .map(set -> new WorkoutSetView(set.count(), set.weightGrams()))
                .toList();
        return new WorkoutExerciseView(exercise.exercise().value(), sets);
    }

    private PlanDayView dayViewOf(PlanDay day) {
        List<PlanExerciseView> exercises =
                day.exercises().stream().map(this::planExerciseViewOf).toList();
        return new PlanDayView(day.name(), day.weekday(), exercises);
    }

    private PlanExerciseView planExerciseViewOf(PlanExercise exercise) {
        PlanTarget target = exercise.target();
        return new PlanExerciseView(
                exercise.exercise().value(),
                target.sets(),
                target.countFrom(),
                target.countTo(),
                target.countStep(),
                target.weightStepGrams());
    }
}
