package com.sladamos.organizer.infrastructure.reminder;

import com.sladamos.core.DesktopNotice;
import com.sladamos.core.DesktopNoticeBoard;
import com.sladamos.organizer.application.reminder.RemindedTask;
import com.sladamos.organizer.application.reminder.RemindedWarranty;
import com.sladamos.organizer.application.reminder.ReminderNotices;
import com.sladamos.organizer.application.reminder.WaitingReminders;
import java.text.MessageFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class DesktopReminderNotices implements ReminderNotices {

    private static final String ORGANIZER_PAGE = "/organizer/";
    private static final String WARRANTY_PAGE = "/organizer/warranties?open=";
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private final DesktopNoticeBoard desktopNoticeBoard;
    private final Clock clock;
    private final Locale locale = Locale.getDefault();
    private final ResourceBundle texts = ResourceBundle.getBundle("organizer-notices", locale);
    private final DateTimeFormatter day = DateTimeFormatter.ofPattern("EEEE d MMMM", locale);
    private final DateTimeFormatter fullDay = DateTimeFormatter.ofPattern("d MMMM yyyy", locale);

    public DesktopReminderNotices(DesktopNoticeBoard desktopNoticeBoard, @Qualifier("organizerClock") Clock clock) {
        this.desktopNoticeBoard = desktopNoticeBoard;
        this.clock = clock;
    }

    @Override
    public void show(WaitingReminders waitingReminders) {
        DesktopNotice notice = waitingReminders.count() == 1 ? single(waitingReminders) : many(waitingReminders);
        desktopNoticeBoard.post(notice);
    }

    private DesktopNotice single(WaitingReminders waitingReminders) {
        return waitingReminders.warranties().stream()
                .findFirst()
                .map(this::single)
                .orElseGet(() -> single(waitingReminders.tasks().getFirst()));
    }

    private DesktopNotice single(RemindedWarranty warranty) {
        String text = ending("reminder.one.warranty", warranty);
        return new DesktopNotice(
                warranty.name(), text, WARRANTY_PAGE + warranty.id().value());
    }

    private DesktopNotice single(RemindedTask remindedTask) {
        String title = MessageFormat.format(texts.getString("reminder.one.title"), remindedTask.title());
        String text = MessageFormat.format(texts.getString("reminder.one.text"), when(remindedTask));
        return new DesktopNotice(title, text, ORGANIZER_PAGE);
    }

    private DesktopNotice many(WaitingReminders waitingReminders) {
        String title = MessageFormat.format(texts.getString("reminder.many.title"), waitingReminders.count());
        Stream<String> tasks = waitingReminders.tasks().stream()
                .map(remindedTask -> remindedTask.title() + " – " + when(remindedTask));
        Stream<String> warranties = waitingReminders.warranties().stream()
                .map(warranty -> warranty.name() + " – " + ending("reminder.warranty", warranty));
        String text = Stream.concat(tasks, warranties).collect(Collectors.joining("\n"));
        return new DesktopNotice(title, text, ORGANIZER_PAGE);
    }

    private String ending(String textKey, RemindedWarranty warranty) {
        return MessageFormat.format(texts.getString(textKey), fullDay.format(warranty.validUntil()));
    }

    private String when(RemindedTask remindedTask) {
        LocalDate today = LocalDate.now(clock);
        LocalDate date = remindedTask.due().date();
        String dayText = dayText(date, today);
        return remindedTask
                .due()
                .time()
                .map(time -> dayText + ", " + HOUR.format(time))
                .orElse(dayText);
    }

    private String dayText(LocalDate date, LocalDate today) {
        if (date.equals(today)) {
            return texts.getString("reminder.today");
        }
        if (date.equals(today.plusDays(1))) {
            return texts.getString("reminder.tomorrow");
        }
        if (date.isBefore(today)) {
            return MessageFormat.format(texts.getString("reminder.overdue"), day.format(date));
        }
        return day.format(date);
    }
}
