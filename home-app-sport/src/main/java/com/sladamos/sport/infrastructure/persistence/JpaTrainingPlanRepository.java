package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.gym.TrainingPlan;
import com.sladamos.sport.domain.gym.TrainingPlanId;
import com.sladamos.sport.domain.gym.TrainingPlanRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaTrainingPlanRepository implements TrainingPlanRepository {

    private final TrainingPlanJpaEntityRepository trainingPlanJpaEntityRepository;
    private final GymPersistenceMapper gymPersistenceMapper;

    public JpaTrainingPlanRepository(
            TrainingPlanJpaEntityRepository trainingPlanJpaEntityRepository,
            GymPersistenceMapper gymPersistenceMapper) {
        this.trainingPlanJpaEntityRepository = trainingPlanJpaEntityRepository;
        this.gymPersistenceMapper = gymPersistenceMapper;
    }

    @Override
    public List<TrainingPlan> all() {
        return trainingPlanJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(gymPersistenceMapper::toPlan)
                .toList();
    }

    @Override
    public Optional<TrainingPlan> findById(TrainingPlanId id) {
        return trainingPlanJpaEntityRepository.findById(id.value()).map(gymPersistenceMapper::toPlan);
    }

    @Override
    public TrainingPlan get(TrainingPlanId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(TrainingPlan plan) {
        UUID id = plan.id().value();
        TrainingPlanJpaEntity entity =
                trainingPlanJpaEntityRepository.findById(id).orElseGet(() -> new TrainingPlanJpaEntity(id));
        gymPersistenceMapper.copy(plan, entity);
        trainingPlanJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(TrainingPlanId id) {
        trainingPlanJpaEntityRepository.deleteById(id.value());
        trainingPlanJpaEntityRepository.flush();
    }
}
