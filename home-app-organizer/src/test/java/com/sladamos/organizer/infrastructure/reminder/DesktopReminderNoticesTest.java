package com.sladamos.organizer.infrastructure.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.core.DesktopNotice;
import com.sladamos.core.DesktopNoticeBoard;
import com.sladamos.organizer.application.reminder.RemindedTask;
import com.sladamos.organizer.application.reminder.RemindedWarranty;
import com.sladamos.organizer.application.reminder.WaitingReminders;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DesktopReminderNoticesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private static final UUID WARRANTY = UUID.fromString("0b213d0b-801f-48d0-89ee-d52da70356fa");

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T08:00:00Z"), ZoneOffset.UTC);
    private final Locale localeBefore = Locale.getDefault();
    private final List<DesktopNotice> shown = new ArrayList<>();
    private final DesktopNoticeBoard desktopNoticeBoard = new DesktopNoticeBoard();

    @BeforeEach
    void listen() {
        desktopNoticeBoard.attach(shown::add);
    }

    @AfterEach
    void bringTheLocaleBack() {
        Locale.setDefault(localeBefore);
    }

    private void show(String language, RemindedTask... tasks) {
        Locale.setDefault(Locale.of(language));
        new DesktopReminderNotices(desktopNoticeBoard, clock).show(new WaitingReminders(List.of(tasks), List.of()));
    }

    private void showWithWarranty(String language, RemindedTask... tasks) {
        Locale.setDefault(Locale.of(language));
        RemindedWarranty warranty =
                new RemindedWarranty(new WarrantyId(WARRANTY), "Słuchawki Sony", LocalDate.of(2027, 1, 5));
        WaitingReminders waitingReminders = new WaitingReminders(List.of(tasks), List.of(warranty));
        new DesktopReminderNotices(desktopNoticeBoard, clock).show(waitingReminders);
    }

    private RemindedTask task(String title, LocalDate date) {
        return new RemindedTask(title, new TaskDue(date, Optional.empty()));
    }

    @Test
    void namesOneTaskInTheTitleAndOpensTheOrganizer() {
        TaskDue due = new TaskDue(TODAY, Optional.of(LocalTime.of(18, 0)));

        show("pl", new RemindedTask("Odebrać paczkę", due));

        assertThat(shown)
                .containsExactly(
                        new DesktopNotice("Przypomnienie: Odebrać paczkę", "Termin: dziś, 18:00", "/organizer/"));
    }

    @Test
    void namesAnEndingWarrantyAndOpensIt() {
        showWithWarranty("pl");
        showWithWarranty("en");

        String page = "/organizer/warranties?open=" + WARRANTY;
        assertThat(shown)
                .containsExactly(
                        new DesktopNotice("Słuchawki Sony", "Gwarancja kończy się 5 stycznia 2027", page),
                        new DesktopNotice("Słuchawki Sony", "Warranty ends on 5 January 2027", page));
    }

    @Test
    void listsAWarrantyAfterTheTasks() {
        showWithWarranty("pl", task("Dentysta", TODAY.plusDays(1)));

        assertThat(shown)
                .containsExactly(new DesktopNotice(
                        "Przypomnienia (2)",
                        "Dentysta – jutro\nSłuchawki Sony – gwarancja kończy się 5 stycznia 2027",
                        "/organizer/"));
    }

    @Test
    void putsManyTasksInOneNoticeWithTheirDays() {
        show(
                "pl",
                task("Prąd", LocalDate.of(2026, 12, 15)),
                task("Dentysta", TODAY.plusDays(1)),
                task("Prezent", LocalDate.of(2026, 12, 20)));

        assertThat(shown)
                .containsExactly(new DesktopNotice(
                        "Przypomnienia (3)",
                        "Prąd – po terminie od wtorek 15 grudnia\nDentysta – jutro\nPrezent – niedziela 20 grudnia",
                        "/organizer/"));
    }

    @Test
    void speaksEnglishOnAnEnglishComputer() {
        show("en", task("Dentist", TODAY));

        assertThat(shown).containsExactly(new DesktopNotice("Reminder: Dentist", "Due today", "/organizer/"));
    }

    @Test
    void keepsBracesAndApostrophesOfTheTitle() {
        show("en", task("Mum's {0} gift", TODAY));

        assertThat(shown).extracting(DesktopNotice::title).containsExactly("Reminder: Mum's {0} gift");
    }
}
