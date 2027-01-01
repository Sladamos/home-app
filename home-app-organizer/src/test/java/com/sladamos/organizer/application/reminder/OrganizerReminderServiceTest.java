package com.sladamos.organizer.application.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.reminder.ShownReminders;
import com.sladamos.organizer.domain.task.DoneMoment;
import com.sladamos.organizer.domain.task.NextDue;
import com.sladamos.organizer.domain.task.NextDueChoice;
import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.ReminderRepeat;
import com.sladamos.organizer.domain.task.ReminderStart;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import com.sladamos.organizer.domain.warranty.ShownWarrantyReminderRepository;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyDescription;
import com.sladamos.organizer.domain.warranty.WarrantyDetails;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyName;
import com.sladamos.organizer.domain.warranty.WarrantyPurchase;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import com.sladamos.organizer.domain.warranty.WarrantyTerm;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrganizerReminderServiceTest {

    private static final QuietHours NIGHT = new QuietHours();

    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

    private final InMemoryTasks tasks = new InMemoryTasks();
    private final InMemoryShownReminders shownReminders = new InMemoryShownReminders();
    private final InMemoryWarranties warranties = new InMemoryWarranties();
    private final InMemoryShownWarrantyReminders shownWarrantyReminders = new InMemoryShownWarrantyReminders();
    private final FixedSettings settings = new FixedSettings();
    private final RecordedNotices notices = new RecordedNotices();

    @Test
    void remindsOnTheDayAfterTheChosenHourAndOnlyOnce() {
        Task task = taskDueIn(2, Optional.empty());

        OrganizerReminderService service = serviceAt(TODAY.atTime(8, 0));
        service.remindNow();
        service.remindNow();

        assertThat(notices.shown)
                .containsExactly(List.of(new RemindedTask(
                        task.details().title().value(), task.timing().due().orElseThrow())));
        assertThat(shownReminders.shown).containsEntry(task.id(), TODAY.atTime(8, 0));
    }

    @Test
    void waitsForTheChosenHour() {
        taskDueIn(2, Optional.empty());

        serviceAt(TODAY.atTime(7, 59)).remindNow();

        assertThat(notices.shown).isEmpty();
    }

    @Test
    void staysQuietWhenWindowsNotificationsAreOff() {
        taskDueIn(2, Optional.empty());
        settings.current = new ReminderSettings(LocalTime.of(8, 0), false);

        serviceAt(TODAY.atTime(12, 0)).remindNow();

        assertThat(notices.shown).isEmpty();
    }

    @Test
    void catchesUpAReminderMissedWhileHomeAppWasClosed() {
        Task task = taskDueIn(0, Optional.empty());

        serviceAt(TODAY.plusDays(3).atTime(9, 30)).remindNow();

        assertThat(notices.shown).hasSize(1);
        assertThat(shownReminders.shown)
                .containsEntry(task.id(), TODAY.plusDays(3).atTime(9, 30));
    }

    @Test
    void remindsAgainOnTheNextRepeatDay() {
        Task task = taskDueIn(2, Optional.of(2));
        shownReminders.shown.put(task.id(), TODAY.atTime(8, 0));

        serviceAt(TODAY.plusDays(1).atTime(10, 0)).remindNow();
        serviceAt(TODAY.plusDays(2).atTime(10, 0)).remindNow();

        assertThat(notices.shown).hasSize(1);
    }

    @Test
    void forgetsFinishedTasks() {
        Task task = taskDueIn(2, Optional.empty());
        tasks.save(task.completed(
                new DoneMoment(TODAY.atTime(12, 0), NIGHT), new NextDue(NextDueChoice.SCHEDULE, Optional.empty())));

        serviceAt(TODAY.atTime(9, 0)).remindNow();

        assertThat(notices.shown).isEmpty();
    }

    @Test
    void showsEveryReminderOfTheDayTogether() {
        taskDueIn(2, Optional.empty());
        taskDueIn(2, Optional.empty());

        serviceAt(TODAY.atTime(9, 0)).remindNow();

        assertThat(notices.shown).hasSize(1);
        assertThat(notices.shown.getFirst()).hasSize(2);
    }

    @Test
    void remindsOnTheDayAtTheHourOfTheTask() {
        taskDueIn(0, Optional.empty());

        serviceAt(TODAY.atTime(17, 59)).remindNow();
        assertThat(notices.shown).isEmpty();

        serviceAt(TODAY.atTime(18, 0)).remindNow();
        assertThat(notices.shown).hasSize(1);
    }

    @Test
    void waitsForTheUsualHourWithAReminderMissedOnAnEarlierDay() {
        taskDueIn(0, Optional.empty());

        serviceAt(TODAY.plusDays(1).atTime(7, 0)).remindNow();
        assertThat(notices.shown).isEmpty();

        serviceAt(TODAY.plusDays(1).atTime(8, 0)).remindNow();
        serviceAt(TODAY.plusDays(2).atTime(8, 0)).remindNow();
        assertThat(notices.shown).hasSize(1);
    }

    @Test
    void remindsAgainWhenTheTaskWasMovedToALaterHour() {
        Task task = taskDueIn(0, Optional.empty());
        shownReminders.shown.put(task.id(), TODAY.atTime(8, 0));

        serviceAt(TODAY.atTime(18, 0)).remindNow();

        assertThat(notices.shown).hasSize(1);
    }

    @Test
    void namesOverdueTasksOnceADayWhenHomeAppStarts() {
        overdueTaskWithoutReminder();
        taskDueIn(2, Optional.empty());

        OrganizerReminderService service = serviceAt(TODAY.atTime(9, 30));
        service.remindAtStart();
        service.remindAtStart();

        assertThat(notices.shown).hasSize(1);
        assertThat(notices.shown.getFirst()).hasSize(2);
        serviceAt(TODAY.plusDays(1).atTime(9, 30)).remindAtStart();
        assertThat(notices.shown).hasSize(2);
        assertThat(notices.shown.getLast()).hasSize(1);
    }

    @Test
    void staysQuietAboutOverdueTasksBeforeTheUsualHourAndWhileRunning() {
        overdueTaskWithoutReminder();

        serviceAt(TODAY.atTime(7, 30)).remindAtStart();
        serviceAt(TODAY.atTime(9, 30)).remindNow();

        assertThat(notices.shown).isEmpty();
    }

    @Test
    void staysQuietAtTheStartWhenWindowsNotificationsAreOff() {
        overdueTaskWithoutReminder();
        settings.current = new ReminderSettings(LocalTime.of(8, 0), false);

        serviceAt(TODAY.atTime(9, 30)).remindAtStart();

        assertThat(notices.shown).isEmpty();
    }

    @Test
    void remindsOnceAboutAnEndingWarranty() {
        Warranty warranty = warrantyUntil(TODAY.plusMonths(1));

        serviceAt(TODAY.minusDays(1).atTime(12, 0)).remindNow();
        serviceAt(TODAY.atTime(8, 0)).remindNow();
        serviceAt(TODAY.atTime(8, 1)).remindNow();
        serviceAt(TODAY.plusDays(1).atTime(9, 0)).remindAtStart();

        assertThat(notices.shownWarranties).containsExactly(List.of("Pralka"));
        assertThat(shownWarrantyReminders.shown).containsEntry(warranty.id(), TODAY.atTime(8, 0));
    }

    @Test
    void remindsAgainAboutAWarrantyThatWasMadeLonger() {
        Warranty warranty = warrantyUntil(TODAY.plusMonths(1));
        serviceAt(TODAY.atTime(8, 0)).remindNow();
        WarrantyTerm longer =
                new WarrantyTerm(TODAY.plusMonths(13), warranty.term().reminder());
        warranties.save(warranty.edited(warranty.details(), longer));

        serviceAt(TODAY.plusDays(1).atTime(8, 0)).remindNow();
        assertThat(notices.shownWarranties).hasSize(1);
        serviceAt(TODAY.plusMonths(12).atTime(8, 0)).remindNow();
        assertThat(notices.shownWarranties).hasSize(2);
    }

    @Test
    void showsTasksAndWarrantiesInOneNotice() {
        taskDueIn(2, Optional.empty());
        warrantyUntil(TODAY.plusDays(10));

        serviceAt(TODAY.atTime(8, 0)).remindNow();

        assertThat(notices.shown).hasSize(1);
        assertThat(notices.shown.getFirst()).hasSize(1);
        assertThat(notices.shownWarranties.getFirst()).hasSize(1);
    }

    @Test
    void staysQuietAboutWarrantiesWhenWindowsNotificationsAreOff() {
        warrantyUntil(TODAY.plusDays(10));
        settings.current = new ReminderSettings(LocalTime.of(8, 0), false);

        serviceAt(TODAY.atTime(9, 0)).remindNow();

        assertThat(notices.shownWarranties).isEmpty();
        assertThat(shownWarrantyReminders.shown).isEmpty();
    }

    @Test
    void remindsEveryHourUntilTheTaskIsDoneButNotAtNight() {
        taskDueAtSixRemindedEveryHour();

        for (LocalDateTime now = TODAY.atTime(17, 0);
                now.isBefore(TODAY.plusDays(1).atTime(9, 30));
                now = now.plusMinutes(1)) {
            serviceAt(now).remindNow();
        }

        assertThat(notices.shown).hasSize(6);
        assertThat(shownReminders.shown.values())
                .containsExactly(TODAY.plusDays(1).atTime(9, 0));
    }

    @Test
    void showsOneReminderInsteadOfAllMissedWhileHomeAppWasClosed() {
        taskDueAtSixRemindedEveryHour();

        serviceAt(TODAY.atTime(21, 20)).remindAtStart();
        serviceAt(TODAY.atTime(21, 21)).remindNow();

        assertThat(notices.shown).hasSize(1);
    }

    private void taskDueAtSixRemindedEveryHour() {
        TaskDue due = new TaskDue(TODAY, Optional.of(LocalTime.of(18, 0)));
        ReminderRepeat everyHour = new ReminderRepeat(Optional.empty(), Optional.of(60));
        ReminderStart atSix = new ReminderStart(new ReminderLead(0, PeriodUnit.DAY));
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.of(due), once, Optional.of(new TaskReminder(atSix, everyHour)));
        TaskDetails details = new TaskDetails(new TaskTitle("Paczka"), new TaskDescription(""));
        tasks.save(new Task(new TaskId(UUID.randomUUID()), details, timing));
    }

    private Warranty warrantyUntil(LocalDate validUntil) {
        WarrantyDetails details = new WarrantyDetails(
                new WarrantyName("Pralka"), new WarrantyPurchase("", Optional.empty()), new WarrantyDescription(""));
        WarrantyTerm term = new WarrantyTerm(validUntil, Optional.of(new ReminderLead(1, PeriodUnit.MONTH)));
        Warranty warranty = new Warranty(new WarrantyId(UUID.randomUUID()), details, term);
        warranties.save(warranty);
        return warranty;
    }

    private void overdueTaskWithoutReminder() {
        TaskDue due = new TaskDue(TODAY.minusDays(30), Optional.empty());
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.of(due), once, Optional.empty());
        TaskDetails details = new TaskDetails(new TaskTitle("Kurtka"), new TaskDescription(""));
        tasks.save(new Task(new TaskId(UUID.randomUUID()), details, timing));
    }

    private Task taskDueIn(int days, Optional<Integer> repeatEveryDays) {
        TaskDue due = new TaskDue(TODAY.plusDays(days), Optional.of(LocalTime.of(18, 0)));
        TaskReminder reminder = new TaskReminder(new ReminderLead(days, PeriodUnit.DAY), repeatEveryDays);
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.of(due), once, Optional.of(reminder));
        TaskDetails details = new TaskDetails(new TaskTitle("Zadanie " + tasks.saved.size()), new TaskDescription(""));
        Task task = new Task(new TaskId(UUID.randomUUID()), details, timing);
        tasks.save(task);
        return task;
    }

    private OrganizerReminderService serviceAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZONE);
        return new OrganizerReminderService(
                tasks,
                shownReminders,
                new WarrantyReminderService(warranties, shownWarrantyReminders),
                settings,
                notices,
                clock);
    }

    private static final class InMemoryTasks implements TaskRepository {

        private final Map<TaskId, Task> saved = new LinkedHashMap<>();

        @Override
        public List<Task> all() {
            return List.copyOf(saved.values());
        }

        @Override
        public List<Task> active() {
            return saved.values().stream().filter(task -> !task.isInTrash()).toList();
        }

        @Override
        public List<Task> trashed() {
            return saved.values().stream().filter(Task::isInTrash).toList();
        }

        @Override
        public Optional<Task> findById(TaskId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public Task get(TaskId id) {
            return saved.get(id);
        }

        @Override
        public void save(Task task) {
            saved.put(task.id(), task);
        }

        @Override
        public void remove(TaskId id) {
            saved.remove(id);
        }
    }

    private static final class InMemoryShownReminders implements ShownReminderRepository {

        private final Map<TaskId, LocalDateTime> shown = new HashMap<>();

        @Override
        public ShownReminders<TaskId> shown() {
            return new ShownReminders<>(shown);
        }

        @Override
        public void markShown(TaskId taskId, LocalDateTime time) {
            shown.put(taskId, time);
        }
    }

    private static final class InMemoryWarranties implements WarrantyRepository {

        private final Map<WarrantyId, Warranty> saved = new LinkedHashMap<>();

        @Override
        public List<Warranty> all() {
            return List.copyOf(saved.values());
        }

        @Override
        public List<Warranty> active() {
            return saved.values().stream()
                    .filter(warranty -> !warranty.isInTrash())
                    .toList();
        }

        @Override
        public List<Warranty> trashed() {
            return saved.values().stream().filter(Warranty::isInTrash).toList();
        }

        @Override
        public Optional<Warranty> findById(WarrantyId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public Warranty get(WarrantyId id) {
            return saved.get(id);
        }

        @Override
        public void save(Warranty warranty) {
            saved.put(warranty.id(), warranty);
        }

        @Override
        public void remove(WarrantyId id) {
            saved.remove(id);
        }
    }

    private static final class InMemoryShownWarrantyReminders implements ShownWarrantyReminderRepository {

        private final Map<WarrantyId, LocalDateTime> shown = new HashMap<>();

        @Override
        public ShownReminders<WarrantyId> shown() {
            return new ShownReminders<>(shown);
        }

        @Override
        public void markShown(WarrantyId warrantyId, LocalDateTime time) {
            shown.put(warrantyId, time);
        }
    }

    private static final class FixedSettings implements ReminderSettingsRepository {

        private ReminderSettings current = new ReminderSettings(LocalTime.of(8, 0), true);

        @Override
        public ReminderSettings current() {
            return current;
        }

        @Override
        public void save(ReminderSettings settings) {
            current = settings;
        }
    }

    private static final class RecordedNotices implements ReminderNotices {

        private final List<List<RemindedTask>> shown = new ArrayList<>();
        private final List<List<String>> shownWarranties = new ArrayList<>();

        @Override
        public void show(WaitingReminders waitingReminders) {
            shown.add(waitingReminders.tasks());
            List<String> names = waitingReminders.warranties().stream()
                    .map(RemindedWarranty::name)
                    .toList();
            shownWarranties.add(names);
        }
    }
}
