package com.sladamos.sport.application.gym;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.gym.TrainingPlan;
import com.sladamos.sport.domain.gym.TrainingPlanDetails;
import com.sladamos.sport.domain.gym.TrainingPlanId;
import com.sladamos.sport.domain.gym.TrainingPlanRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportTrainingPlanService {

    private final TrainingPlanRepository trainingPlanRepository;
    private final ExerciseCheckService exerciseCheckService;
    private final GymViewMapper gymViewMapper;

    public SportTrainingPlanService(
            TrainingPlanRepository trainingPlanRepository,
            ExerciseCheckService exerciseCheckService,
            GymViewMapper gymViewMapper) {
        this.trainingPlanRepository = trainingPlanRepository;
        this.exerciseCheckService = exerciseCheckService;
        this.gymViewMapper = gymViewMapper;
    }

    @Transactional(readOnly = true)
    public List<TrainingPlanView> all() {
        return trainingPlanRepository.all().stream()
                .map(gymViewMapper::planViewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public TrainingPlanView plan(TrainingPlanId id) {
        TrainingPlan plan = trainingPlanRepository.get(id);
        return gymViewMapper.planViewOf(plan);
    }

    public PutOutcome put(PutTrainingPlanCommand command) {
        exerciseCheckService.ensureKnown(command.details().exercises());
        Optional<TrainingPlan> existing = trainingPlanRepository.findById(command.id());
        boolean firstActive = existing.map(TrainingPlan::active).orElseGet(() -> !anotherIsActive(command.id()));
        boolean active = command.active().orElse(firstActive);
        TrainingPlan plan = new TrainingPlan(command.id(), command.details(), active);
        save(plan);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeTrainingPlanCommand command) {
        TrainingPlan plan = trainingPlanRepository.get(command.id());
        TrainingPlanDetails details = command.changes().appliedTo(plan.details());
        exerciseCheckService.ensureKnown(details.exercises());
        boolean active = command.changes().active().orElse(plan.active());
        TrainingPlan changed = plan.changed(details).activated(active);
        save(changed);
    }

    public void remove(TrainingPlanId id) {
        Optional<TrainingPlan> removed = trainingPlanRepository.findById(id);
        if (removed.isEmpty()) {
            return;
        }
        trainingPlanRepository.remove(id);
        if (removed.get().active()) {
            List<TrainingPlan> rest = trainingPlanRepository.all();
            rest.stream().findFirst().map(plan -> plan.activated(true)).ifPresent(trainingPlanRepository::save);
        }
    }

    private void save(TrainingPlan plan) {
        if (plan.active()) {
            List<TrainingPlan> others = trainingPlanRepository.all();
            others.stream()
                    .filter(other -> other.active() && !other.id().equals(plan.id()))
                    .map(other -> other.activated(false))
                    .forEach(trainingPlanRepository::save);
        }
        trainingPlanRepository.save(plan);
    }

    private boolean anotherIsActive(TrainingPlanId id) {
        return trainingPlanRepository.all().stream()
                .anyMatch(plan -> plan.active() && !plan.id().equals(id));
    }
}
