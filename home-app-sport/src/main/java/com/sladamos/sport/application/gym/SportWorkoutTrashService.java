package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.Workout;
import com.sladamos.sport.domain.gym.WorkoutId;
import com.sladamos.sport.domain.gym.WorkoutRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportWorkoutTrashService {

    private final WorkoutRepository workoutRepository;
    private final GymViewMapper gymViewMapper;
    private final Clock clock;

    public SportWorkoutTrashService(
            WorkoutRepository workoutRepository, GymViewMapper gymViewMapper, @Qualifier("sportClock") Clock clock) {
        this.workoutRepository = workoutRepository;
        this.gymViewMapper = gymViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedWorkoutView> all() {
        return workoutRepository.trashed().stream()
                .map(gymViewMapper::trashedWorkoutViewOf)
                .toList();
    }

    public void moveToTrash(WorkoutId id) {
        Workout workout = workoutRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Workout trashed = workout.trashed(today);
        workoutRepository.save(trashed);
    }

    public void restore(WorkoutId id) {
        Workout workout = workoutRepository.get(id);
        Workout restored = workout.restored();
        workoutRepository.save(restored);
    }

    public void empty() {
        List<Workout> trashed = workoutRepository.trashed();
        trashed.stream().map(Workout::id).forEach(workoutRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Workout> trashed = workoutRepository.trashed();
        trashed.stream()
                .filter(workout -> workout.trash().isDueForPurge(today))
                .map(Workout::id)
                .forEach(workoutRepository::remove);
    }
}
