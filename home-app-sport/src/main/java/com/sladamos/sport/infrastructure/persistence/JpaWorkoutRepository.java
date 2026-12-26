package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.gym.Workout;
import com.sladamos.sport.domain.gym.WorkoutId;
import com.sladamos.sport.domain.gym.WorkoutRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaWorkoutRepository implements WorkoutRepository {

    private final WorkoutJpaEntityRepository workoutJpaEntityRepository;
    private final GymPersistenceMapper gymPersistenceMapper;

    public JpaWorkoutRepository(
            WorkoutJpaEntityRepository workoutJpaEntityRepository, GymPersistenceMapper gymPersistenceMapper) {
        this.workoutJpaEntityRepository = workoutJpaEntityRepository;
        this.gymPersistenceMapper = gymPersistenceMapper;
    }

    @Override
    public List<Workout> all() {
        return workoutJpaEntityRepository.findAllByOrderByTrainedOnDescEntryNumberDesc().stream()
                .map(gymPersistenceMapper::toWorkout)
                .toList();
    }

    @Override
    public List<Workout> active() {
        return workoutJpaEntityRepository.findAllByTrashedOnIsNullOrderByTrainedOnDescEntryNumberDesc().stream()
                .map(gymPersistenceMapper::toWorkout)
                .toList();
    }

    @Override
    public List<Workout> trashed() {
        return workoutJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(gymPersistenceMapper::toWorkout)
                .toList();
    }

    @Override
    public Optional<Workout> findById(WorkoutId id) {
        return workoutJpaEntityRepository.findById(id.value()).map(gymPersistenceMapper::toWorkout);
    }

    @Override
    public Workout get(WorkoutId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(Workout workout) {
        UUID id = workout.id().value();
        WorkoutJpaEntity entity = workoutJpaEntityRepository.findById(id).orElseGet(() -> new WorkoutJpaEntity(id));
        gymPersistenceMapper.copy(workout, entity);
        workoutJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(WorkoutId id) {
        workoutJpaEntityRepository.deleteById(id.value());
        workoutJpaEntityRepository.flush();
    }
}
