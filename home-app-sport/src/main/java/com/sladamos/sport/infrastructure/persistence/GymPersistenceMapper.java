package com.sladamos.sport.infrastructure.persistence;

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
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

@Component
public class GymPersistenceMapper {

    public Exercise toExercise(ExerciseJpaEntity entity) {
        ExerciseDetails details = new ExerciseDetails(entity.getName(), entity.getKind());
        return new Exercise(new ExerciseId(entity.getId()), details);
    }

    public void copy(Exercise exercise, ExerciseJpaEntity entity) {
        entity.setName(exercise.details().name());
        entity.setKind(exercise.details().kind());
    }

    public TrainingPlan toPlan(TrainingPlanJpaEntity entity) {
        List<PlanDayJpaValue> dayValues = entity.getDays();
        List<PlanExerciseJpaValue> exerciseValues = entity.getExercises();
        List<PlanDay> days = IntStream.range(0, dayValues.size())
                .mapToObj(place -> dayOf(dayValues.get(place), exercisesOfDay(exerciseValues, place)))
                .toList();
        TrainingPlanDetails details = new TrainingPlanDetails(entity.getName(), days);
        return new TrainingPlan(new TrainingPlanId(entity.getId()), details, entity.isActive());
    }

    public void copy(TrainingPlan plan, TrainingPlanJpaEntity entity) {
        List<PlanDay> days = plan.details().days();
        List<PlanDayJpaValue> dayValues = days.stream()
                .map(day -> new PlanDayJpaValue(day.name(), day.weekday()))
                .toList();
        List<PlanExerciseJpaValue> exerciseValues = IntStream.range(0, days.size())
                .boxed()
                .flatMap(place -> days.get(place).exercises().stream().map(exercise -> valueOf(place, exercise)))
                .toList();
        entity.setName(plan.details().name());
        entity.setActive(plan.active());
        entity.changeDays(dayValues);
        entity.changeExercises(exerciseValues);
    }

    public Workout toWorkout(WorkoutJpaEntity entity) {
        List<WorkoutExerciseJpaValue> exerciseValues = entity.getExercises();
        List<WorkoutSetJpaValue> setValues = entity.getSets();
        List<WorkoutExercise> exercises = IntStream.range(0, exerciseValues.size())
                .mapToObj(place -> new WorkoutExercise(
                        new ExerciseId(exerciseValues.get(place).exerciseId()), setsOfExercise(setValues, place)))
                .toList();
        WorkoutDetails details = new WorkoutDetails(
                entity.getTrainedOn(),
                entity.getName(),
                Optional.ofNullable(entity.getDurationSeconds()),
                entity.getNote(),
                exercises);
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new Workout(new WorkoutId(entity.getId()), details, trash);
    }

    public void copy(Workout workout, WorkoutJpaEntity entity) {
        WorkoutDetails details = workout.details();
        List<WorkoutExercise> exercises = details.exercises();
        List<WorkoutExerciseJpaValue> exerciseValues = exercises.stream()
                .map(exercise -> new WorkoutExerciseJpaValue(exercise.exercise().value()))
                .toList();
        List<WorkoutSetJpaValue> setValues = IntStream.range(0, exercises.size())
                .boxed()
                .flatMap(place -> exercises.get(place).sets().stream()
                        .map(set -> new WorkoutSetJpaValue(place, set.count(), set.weightGrams())))
                .toList();
        entity.setTrainedOn(details.day());
        entity.setName(details.name());
        entity.setDurationSeconds(details.durationSeconds().orElse(null));
        entity.setNote(details.note());
        entity.setTrashedOn(workout.trash().trashedOn().orElse(null));
        entity.changeExercises(exerciseValues);
        entity.changeSets(setValues);
    }

    private PlanDay dayOf(PlanDayJpaValue value, List<PlanExercise> exercises) {
        return new PlanDay(value.name(), value.weekday(), exercises);
    }

    private List<PlanExercise> exercisesOfDay(List<PlanExerciseJpaValue> values, int dayPlace) {
        return values.stream()
                .filter(value -> value.dayPlace() == dayPlace)
                .map(this::planExerciseOf)
                .toList();
    }

    private PlanExercise planExerciseOf(PlanExerciseJpaValue value) {
        PlanTarget target = new PlanTarget(
                value.sets(), value.countFrom(), value.countTo(), value.countStep(), value.weightStepGrams());
        return new PlanExercise(new ExerciseId(value.exerciseId()), target);
    }

    private PlanExerciseJpaValue valueOf(int dayPlace, PlanExercise exercise) {
        PlanTarget target = exercise.target();
        return new PlanExerciseJpaValue(
                dayPlace,
                exercise.exercise().value(),
                target.sets(),
                target.countFrom(),
                target.countTo(),
                target.countStep(),
                target.weightStepGrams());
    }

    private List<WorkoutSet> setsOfExercise(List<WorkoutSetJpaValue> values, int exercisePlace) {
        return values.stream()
                .filter(value -> value.exercisePlace() == exercisePlace)
                .map(value -> new WorkoutSet(value.count(), value.weightGrams()))
                .toList();
    }
}
