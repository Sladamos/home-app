package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.task.TaskId;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaShownReminderRepository implements ShownReminderRepository {

    private final ShownReminderJpaEntityRepository shownReminderJpaEntityRepository;

    public JpaShownReminderRepository(ShownReminderJpaEntityRepository shownReminderJpaEntityRepository) {
        this.shownReminderJpaEntityRepository = shownReminderJpaEntityRepository;
    }

    @Override
    public Optional<LocalDate> shownOn(TaskId taskId) {
        return shownReminderJpaEntityRepository.findById(taskId.value()).map(ShownReminderJpaEntity::getShownOn);
    }

    @Override
    public void markShown(TaskId taskId, LocalDate day) {
        ShownReminderJpaEntity entity = shownReminderJpaEntityRepository
                .findById(taskId.value())
                .orElseGet(() -> new ShownReminderJpaEntity(taskId.value()));
        entity.setShownOn(day);
        shownReminderJpaEntityRepository.save(entity);
    }
}
