package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.contents.GymContents;
import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.ExerciseDetails;
import com.sladamos.sport.domain.gym.ExerciseId;
import com.sladamos.sport.domain.gym.PlanDay;
import com.sladamos.sport.domain.gym.PlanExercise;
import com.sladamos.sport.domain.gym.PlanTarget;
import com.sladamos.sport.domain.gym.TrainingPlan;
import com.sladamos.sport.domain.gym.TrainingPlanDetails;
import com.sladamos.sport.domain.gym.TrainingPlanId;
import com.sladamos.sport.domain.gym.Workout;
import com.sladamos.sport.domain.gym.WorkoutDetails;
import com.sladamos.sport.domain.gym.WorkoutExercise;
import com.sladamos.sport.domain.gym.WorkoutId;
import com.sladamos.sport.domain.gym.WorkoutSet;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class GymBackupDocumentMapper {

    public List<ExerciseBackupDocument> exerciseDocuments(GymContents gym) {
        return gym.exercises().stream()
                .map(exercise -> new ExerciseBackupDocument(
                        exercise.id().value(),
                        exercise.details().name(),
                        exercise.details().kind()))
                .toList();
    }

    public List<TrainingPlanBackupDocument> planDocuments(GymContents gym) {
        return gym.plans().stream().map(this::planDocument).toList();
    }

    public List<WorkoutBackupDocument> workoutDocuments(GymContents gym) {
        return gym.workouts().stream().map(this::workoutDocument).toList();
    }

    public GymContents gymOf(SportBackupDocument document) {
        List<Exercise> exercises = listOf(document.exercises()).stream()
                .map(exercise -> new Exercise(
                        new ExerciseId(exercise.id()), new ExerciseDetails(exercise.name(), exercise.kind())))
                .toList();
        List<TrainingPlan> plans =
                listOf(document.plans()).stream().map(this::plan).toList();
        List<Workout> workouts =
                listOf(document.workouts()).stream().map(this::workout).toList();
        return new GymContents(exercises, plans, workouts);
    }

    private TrainingPlanBackupDocument planDocument(TrainingPlan plan) {
        List<PlanDayBackupDocument> days =
                plan.details().days().stream().map(this::dayDocument).toList();
        return new TrainingPlanBackupDocument(plan.id().value(), plan.details().name(), plan.active(), days);
    }

    private PlanDayBackupDocument dayDocument(PlanDay day) {
        List<PlanExerciseBackupDocument> exercises =
                day.exercises().stream().map(this::planExerciseDocument).toList();
        return new PlanDayBackupDocument(day.name(), day.weekday(), exercises);
    }

    private PlanExerciseBackupDocument planExerciseDocument(PlanExercise exercise) {
        PlanTarget target = exercise.target();
        return new PlanExerciseBackupDocument(
                exercise.exercise().value(),
                target.sets(),
                target.countFrom(),
                target.countTo(),
                target.countStep(),
                target.weightStepGrams());
    }

    private TrainingPlan plan(TrainingPlanBackupDocument document) {
        List<PlanDay> days = listOf(document.days()).stream().map(this::day).toList();
        TrainingPlanDetails details = new TrainingPlanDetails(document.name(), days);
        return new TrainingPlan(new TrainingPlanId(document.id()), details, document.active());
    }

    private PlanDay day(PlanDayBackupDocument document) {
        List<PlanExercise> exercises =
                listOf(document.exercises()).stream().map(this::planExercise).toList();
        return new PlanDay(document.name(), document.weekday(), exercises);
    }

    private PlanExercise planExercise(PlanExerciseBackupDocument document) {
        PlanTarget target = new PlanTarget(
                document.sets(),
                document.countFrom(),
                document.countTo(),
                document.countStep(),
                document.weightStepGrams());
        return new PlanExercise(new ExerciseId(document.exerciseId()), target);
    }

    private WorkoutBackupDocument workoutDocument(Workout workout) {
        WorkoutDetails details = workout.details();
        List<WorkoutExerciseBackupDocument> exercises =
                details.exercises().stream().map(this::workoutExerciseDocument).toList();
        return new WorkoutBackupDocument(
                workout.id().value(),
                details.day(),
                details.name(),
                details.durationSeconds().orElse(null),
                details.note(),
                exercises,
                workout.trash().trashedOn().orElse(null));
    }

    private WorkoutExerciseBackupDocument workoutExerciseDocument(WorkoutExercise exercise) {
        List<WorkoutSetBackupDocument> sets = exercise.sets().stream()
                .map(set -> new WorkoutSetBackupDocument(set.count(), set.weightGrams()))
                .toList();
        return new WorkoutExerciseBackupDocument(exercise.exercise().value(), sets);
    }

    private Workout workout(WorkoutBackupDocument document) {
        List<WorkoutExercise> exercises =
                listOf(document.exercises()).stream().map(this::workoutExercise).toList();
        WorkoutDetails details = new WorkoutDetails(
                document.day(),
                document.name(),
                Optional.ofNullable(document.durationSeconds()),
                document.note(),
                exercises);
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new Workout(new WorkoutId(document.id()), details, trash);
    }

    private WorkoutExercise workoutExercise(WorkoutExerciseBackupDocument document) {
        List<WorkoutSet> sets = listOf(document.sets()).stream()
                .map(set -> new WorkoutSet(set.count(), set.weightGrams()))
                .toList();
        return new WorkoutExercise(new ExerciseId(document.exerciseId()), sets);
    }

    private <T> List<T> listOf(List<T> documents) {
        return documents == null ? List.of() : documents;
    }
}
