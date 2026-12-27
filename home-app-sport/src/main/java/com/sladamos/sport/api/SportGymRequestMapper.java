package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchExerciseRequest;
import com.sladamos.sport.api.request.PatchTrainingPlanRequest;
import com.sladamos.sport.api.request.PatchWorkoutRequest;
import com.sladamos.sport.api.request.PlanDayRequest;
import com.sladamos.sport.api.request.PlanExerciseRequest;
import com.sladamos.sport.api.request.PutExerciseRequest;
import com.sladamos.sport.api.request.PutTrainingPlanRequest;
import com.sladamos.sport.api.request.PutWorkoutRequest;
import com.sladamos.sport.api.request.WorkoutExerciseRequest;
import com.sladamos.sport.api.request.WorkoutSetRequest;
import com.sladamos.sport.application.gym.ChangeExerciseCommand;
import com.sladamos.sport.application.gym.ChangeTrainingPlanCommand;
import com.sladamos.sport.application.gym.ChangeWorkoutCommand;
import com.sladamos.sport.application.gym.PutExerciseCommand;
import com.sladamos.sport.application.gym.PutTrainingPlanCommand;
import com.sladamos.sport.application.gym.PutWorkoutCommand;
import com.sladamos.sport.domain.gym.ExerciseChanges;
import com.sladamos.sport.domain.gym.ExerciseDetails;
import com.sladamos.sport.domain.gym.ExerciseId;
import com.sladamos.sport.domain.gym.PlanDay;
import com.sladamos.sport.domain.gym.PlanExercise;
import com.sladamos.sport.domain.gym.PlanTarget;
import com.sladamos.sport.domain.gym.TrainingPlanChanges;
import com.sladamos.sport.domain.gym.TrainingPlanDetails;
import com.sladamos.sport.domain.gym.TrainingPlanId;
import com.sladamos.sport.domain.gym.WorkoutChanges;
import com.sladamos.sport.domain.gym.WorkoutDetails;
import com.sladamos.sport.domain.gym.WorkoutExercise;
import com.sladamos.sport.domain.gym.WorkoutId;
import com.sladamos.sport.domain.gym.WorkoutSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SportGymRequestMapper {

    public PutExerciseCommand putExerciseCommand(ExerciseId id, PutExerciseRequest request) {
        ExerciseDetails details = new ExerciseDetails(request.name(), request.kind());
        return new PutExerciseCommand(id, details);
    }

    public ChangeExerciseCommand changeExerciseCommand(ExerciseId id, PatchExerciseRequest request) {
        ExerciseChanges changes =
                new ExerciseChanges(Optional.ofNullable(request.name()), Optional.ofNullable(request.kind()));
        return new ChangeExerciseCommand(id, changes);
    }

    public PutTrainingPlanCommand putPlanCommand(TrainingPlanId id, PutTrainingPlanRequest request) {
        TrainingPlanDetails details = new TrainingPlanDetails(request.name(), daysOf(request.days()));
        return new PutTrainingPlanCommand(id, details, Optional.ofNullable(request.active()));
    }

    public ChangeTrainingPlanCommand changePlanCommand(TrainingPlanId id, PatchTrainingPlanRequest request) {
        TrainingPlanChanges changes = new TrainingPlanChanges(
                Optional.ofNullable(request.name()),
                Optional.ofNullable(request.days()).map(this::daysOf),
                Optional.ofNullable(request.active()));
        return new ChangeTrainingPlanCommand(id, changes);
    }

    public PutWorkoutCommand putWorkoutCommand(WorkoutId id, PutWorkoutRequest request) {
        WorkoutDetails details = new WorkoutDetails(
                request.day(),
                request.name(),
                Optional.ofNullable(request.durationSeconds()),
                request.note(),
                exercisesOf(request.exercises()));
        return new PutWorkoutCommand(id, details);
    }

    public ChangeWorkoutCommand changeWorkoutCommand(WorkoutId id, PatchWorkoutRequest request) {
        WorkoutChanges changes = new WorkoutChanges(
                Optional.ofNullable(request.day()),
                Optional.ofNullable(request.name()),
                Optional.ofNullable(request.durationSeconds()),
                Optional.ofNullable(request.note()),
                Optional.ofNullable(request.exercises()).map(this::exercisesOf));
        return new ChangeWorkoutCommand(id, changes);
    }

    private List<PlanDay> daysOf(List<PlanDayRequest> requests) {
        return Optional.ofNullable(requests).orElse(List.of()).stream()
                .map(this::dayOf)
                .toList();
    }

    private PlanDay dayOf(PlanDayRequest request) {
        List<PlanExercise> exercises = Optional.ofNullable(request.exercises()).orElse(List.of()).stream()
                .map(this::planExerciseOf)
                .toList();
        return new PlanDay(request.name(), request.weekday(), exercises);
    }

    private PlanExercise planExerciseOf(PlanExerciseRequest request) {
        PlanTarget target = new PlanTarget(
                whole(request.sets()),
                whole(request.countFrom()),
                whole(request.countTo()),
                whole(request.countStep()),
                whole(request.weightStepGrams()));
        return new PlanExercise(exerciseIdOf(request.exerciseId()), target);
    }

    private List<WorkoutExercise> exercisesOf(List<WorkoutExerciseRequest> requests) {
        return Optional.ofNullable(requests).orElse(List.of()).stream()
                .map(this::workoutExerciseOf)
                .toList();
    }

    private WorkoutExercise workoutExerciseOf(WorkoutExerciseRequest request) {
        List<WorkoutSet> sets = Optional.ofNullable(request.sets()).orElse(List.of()).stream()
                .map(this::setOf)
                .toList();
        return new WorkoutExercise(exerciseIdOf(request.exerciseId()), sets);
    }

    private WorkoutSet setOf(WorkoutSetRequest request) {
        return new WorkoutSet(whole(request.count()), whole(request.weightGrams()));
    }

    private ExerciseId exerciseIdOf(UUID id) {
        return new ExerciseId(id);
    }

    private int whole(Integer value) {
        return Optional.ofNullable(value).orElse(0);
    }
}
