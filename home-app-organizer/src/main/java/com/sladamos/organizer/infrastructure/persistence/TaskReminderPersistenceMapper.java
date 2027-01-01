package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.ReminderRepeat;
import com.sladamos.organizer.domain.task.ReminderStart;
import com.sladamos.organizer.domain.task.TaskReminder;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Minutes stand next to a reminder on the day, repeated every day. The previous release and older phones, which know
 * only days, still remind then.
 */
@Component
public class TaskReminderPersistenceMapper {

    private static final int EVERY_DAY = 1;

    public Optional<TaskReminder> toReminder(TaskJpaEntity entity) {
        return Optional.ofNullable(entity.getRemindBeforeCount())
                .map(count -> new ReminderLead(count, entity.getRemindBeforeUnit()))
                .map(lead -> new TaskReminder(startOf(lead, entity), repeatOf(entity), entity.isRemindImportant()));
    }

    public void copy(Optional<TaskReminder> reminder, TaskJpaEntity entity) {
        Optional<ReminderStart> start = reminder.map(TaskReminder::start);
        entity.setRemindBeforeCount(start.map(known -> known.lead().count()).orElse(null));
        entity.setRemindBeforeUnit(start.map(known -> known.lead().unit()).orElse(null));
        entity.setRemindBeforeMinutes(
                start.flatMap(ReminderStart::minutesBefore).orElse(null));
        Optional<ReminderRepeat> repeat = reminder.map(TaskReminder::repeat);
        Optional<Integer> everyMinutes = repeat.flatMap(ReminderRepeat::everyMinutes);
        Optional<Integer> everyDays =
                everyMinutes.map(minutes -> EVERY_DAY).or(() -> repeat.flatMap(ReminderRepeat::everyDays));
        entity.setRemindEveryDays(everyDays.orElse(null));
        entity.setRemindEveryMinutes(everyMinutes.orElse(null));
        entity.setRemindImportant(reminder.filter(TaskReminder::important).isPresent());
    }

    private ReminderStart startOf(ReminderLead lead, TaskJpaEntity entity) {
        Optional<Integer> minutesBefore =
                Optional.ofNullable(entity.getRemindBeforeMinutes()).filter(minutes -> lead.count() == 0);
        return new ReminderStart(lead, minutesBefore);
    }

    private ReminderRepeat repeatOf(TaskJpaEntity entity) {
        Optional<Integer> everyDays = Optional.ofNullable(entity.getRemindEveryDays());
        boolean everyDay = everyDays.filter(days -> days == EVERY_DAY).isPresent();
        Optional<Integer> everyMinutes =
                Optional.ofNullable(entity.getRemindEveryMinutes()).filter(minutes -> everyDay);
        return new ReminderRepeat(everyMinutes.isPresent() ? Optional.empty() : everyDays, everyMinutes);
    }
}
