package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.reminder.ShownReminders;
import com.sladamos.organizer.domain.task.TaskId;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaShownReminderRepository implements ShownReminderRepository {

    private final ShownReminderJpaEntityRepository shownReminderJpaEntityRepository;
    private final OrganizerChanges organizerChanges;
    private final KeptRead<ShownReminders<TaskId>> keptShown = new KeptRead<>();

    public JpaShownReminderRepository(
            ShownReminderJpaEntityRepository shownReminderJpaEntityRepository, OrganizerChanges organizerChanges) {
        this.shownReminderJpaEntityRepository = shownReminderJpaEntityRepository;
        this.organizerChanges = organizerChanges;
    }

    @Override
    public ShownReminders<TaskId> shown() {
        Optional<Long> version = organizerChanges.version();
        return keptShown.valueFor(version, this::readShown);
    }

    private ShownReminders<TaskId> readShown() {
        Map<TaskId, LocalDateTime> shownTimes = shownReminderJpaEntityRepository.findAll().stream()
                .collect(Collectors.toMap(shown -> new TaskId(shown.getTaskId()), ShownReminderJpaEntity::getShownAt));
        return new ShownReminders<>(shownTimes);
    }

    @Override
    public void markShown(TaskId taskId, LocalDateTime time) {
        ShownReminderJpaEntity entity = shownReminderJpaEntityRepository
                .findById(taskId.value())
                .orElseGet(() -> new ShownReminderJpaEntity(taskId.value()));
        entity.setShownAt(time);
        shownReminderJpaEntityRepository.save(entity);
    }
}
