package com.sladamos.sport.application.gym;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.gym.Workout;
import com.sladamos.sport.domain.gym.WorkoutDetails;
import com.sladamos.sport.domain.gym.WorkoutId;
import com.sladamos.sport.domain.gym.WorkoutRepository;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportWorkoutService {

    private final WorkoutRepository workoutRepository;
    private final ExerciseCheckService exerciseCheckService;
    private final GymViewMapper gymViewMapper;

    public SportWorkoutService(
            WorkoutRepository workoutRepository,
            ExerciseCheckService exerciseCheckService,
            GymViewMapper gymViewMapper) {
        this.workoutRepository = workoutRepository;
        this.exerciseCheckService = exerciseCheckService;
        this.gymViewMapper = gymViewMapper;
    }

    @Transactional(readOnly = true)
    public List<WorkoutView> all() {
        return workoutRepository.active().stream()
                .map(gymViewMapper::workoutViewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkoutView workout(WorkoutId id) {
        Workout workout = workoutRepository.get(id);
        return gymViewMapper.workoutViewOf(workout);
    }

    public PutOutcome put(PutWorkoutCommand command) {
        exerciseCheckService.ensureKnown(command.details().exercisesInUse());
        Optional<Workout> existing = workoutRepository.findById(command.id());
        Workout workout = existing.map(known -> known.changed(command.details()))
                .orElseGet(() -> new Workout(command.id(), command.details(), new TrashMark(Optional.empty())));
        workoutRepository.save(workout);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeWorkoutCommand command) {
        Workout workout = workoutRepository.get(command.id());
        WorkoutDetails details = command.changes().appliedTo(workout.details());
        exerciseCheckService.ensureKnown(details.exercisesInUse());
        Workout changed = workout.changed(details);
        workoutRepository.save(changed);
    }
}
