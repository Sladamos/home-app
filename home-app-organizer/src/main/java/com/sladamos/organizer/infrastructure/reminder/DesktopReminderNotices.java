package com.sladamos.organizer.infrastructure.reminder;

import com.sladamos.core.DesktopNotice;
import com.sladamos.core.DesktopNoticeBoard;
import com.sladamos.organizer.application.reminder.RemindedTask;
import com.sladamos.organizer.application.reminder.ReminderNotices;
import java.text.MessageFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class DesktopReminderNotices implements ReminderNotices {

    private static final String ORGANIZER_PAGE = "/organizer/";
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private final DesktopNoticeBoard desktopNoticeBoard;
    private final Clock clock;
    private final Locale locale = Locale.getDefault();
    private final ResourceBundle texts = ResourceBundle.getBundle("organizer-notices", locale);
    private final DateTimeFormatter day = DateTimeFormatter.ofPattern("EEEE d MMMM", locale);

    public DesktopReminderNotices(DesktopNoticeBoard desktopNoticeBoard, @Qualifier("organizerClock") Clock clock) {
        this.desktopNoticeBoard = desktopNoticeBoard;
        this.clock = clock;
    }

    @Override
    public void show(List<RemindedTask> remindedTasks) {
        DesktopNotice notice = remindedTasks.size() == 1 ? single(remindedTasks.getFirst()) : many(remindedTasks);
        desktopNoticeBoard.post(notice);
    }

    private DesktopNotice single(RemindedTask remindedTask) {
        String title = MessageFormat.format(texts.getString("reminder.one.title"), remindedTask.title());
        String text = MessageFormat.format(texts.getString("reminder.one.text"), when(remindedTask));
        return new DesktopNotice(title, text, ORGANIZER_PAGE);
    }

    private DesktopNotice many(List<RemindedTask> remindedTasks) {
        String title = MessageFormat.format(texts.getString("reminder.many.title"), remindedTasks.size());
        String text = remindedTasks.stream()
                .map(remindedTask -> remindedTask.title() + " – " + when(remindedTask))
                .collect(Collectors.joining("\n"));
        return new DesktopNotice(title, text, ORGANIZER_PAGE);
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
