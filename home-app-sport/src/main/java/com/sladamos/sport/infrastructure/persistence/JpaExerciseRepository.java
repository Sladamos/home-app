package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.ExerciseId;
import com.sladamos.sport.domain.gym.ExerciseRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaExerciseRepository implements ExerciseRepository {

    private final ExerciseJpaEntityRepository exerciseJpaEntityRepository;
    private final GymPersistenceMapper gymPersistenceMapper;

    public JpaExerciseRepository(
            ExerciseJpaEntityRepository exerciseJpaEntityRepository, GymPersistenceMapper gymPersistenceMapper) {
        this.exerciseJpaEntityRepository = exerciseJpaEntityRepository;
        this.gymPersistenceMapper = gymPersistenceMapper;
    }

    @Override
    public List<Exercise> all() {
        return exerciseJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(gymPersistenceMapper::toExercise)
                .toList();
    }

    @Override
    public Optional<Exercise> findById(ExerciseId id) {
        return exerciseJpaEntityRepository.findById(id.value()).map(gymPersistenceMapper::toExercise);
    }

    @Override
    public Exercise get(ExerciseId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(Exercise exercise) {
        UUID id = exercise.id().value();
        ExerciseJpaEntity entity = exerciseJpaEntityRepository.findById(id).orElseGet(() -> new ExerciseJpaEntity(id));
        gymPersistenceMapper.copy(exercise, entity);
        exerciseJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(ExerciseId id) {
        exerciseJpaEntityRepository.deleteById(id.value());
        exerciseJpaEntityRepository.flush();
    }
}
