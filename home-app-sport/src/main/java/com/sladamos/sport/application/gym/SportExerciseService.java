package com.sladamos.sport.application.gym;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.gym.Exercise;
import com.sladamos.sport.domain.gym.ExerciseDetails;
import com.sladamos.sport.domain.gym.ExerciseId;
import com.sladamos.sport.domain.gym.ExerciseRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseCheckService exerciseCheckService;
    private final GymViewMapper gymViewMapper;

    public SportExerciseService(
            ExerciseRepository exerciseRepository,
            ExerciseCheckService exerciseCheckService,
            GymViewMapper gymViewMapper) {
        this.exerciseRepository = exerciseRepository;
        this.exerciseCheckService = exerciseCheckService;
        this.gymViewMapper = gymViewMapper;
    }

    @Transactional(readOnly = true)
    public List<ExerciseView> all() {
        return exerciseRepository.all().stream()
                .map(gymViewMapper::exerciseViewOf)
                .sorted(Comparator.comparing(ExerciseView::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional(readOnly = true)
    public ExerciseView exercise(ExerciseId id) {
        Exercise exercise = exerciseRepository.get(id);
        return gymViewMapper.exerciseViewOf(exercise);
    }

    public PutOutcome put(PutExerciseCommand command) {
        Optional<Exercise> existing = exerciseRepository.findById(command.id());
        Exercise exercise = new Exercise(command.id(), command.details());
        save(exercise);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeExerciseCommand command) {
        Exercise exercise = exerciseRepository.get(command.id());
        ExerciseDetails details = command.changes().appliedTo(exercise.details());
        save(new Exercise(command.id(), details));
    }

    public void remove(ExerciseId id) {
        if (exerciseRepository.findById(id).isEmpty()) {
            return;
        }
        if (exerciseCheckService.isUsed(id)) {
            throw new SportRuleViolationException("sport.exercise.used");
        }
        exerciseRepository.remove(id);
    }

    private void save(Exercise exercise) {
        boolean nameTaken = exerciseRepository.all().stream().anyMatch(exercise::takesTheNameOf);
        if (nameTaken) {
            throw new SportRuleViolationException("sport.exercise.nameTaken");
        }
        exerciseRepository.save(exercise);
    }
}
