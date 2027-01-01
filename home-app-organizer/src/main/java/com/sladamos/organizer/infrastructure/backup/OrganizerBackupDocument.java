package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record OrganizerBackupDocument(
        int formatVersion,
        Instant createdAt,
        List<TaskDocument> tasks,
        List<CompletionDocument> completions,
        SettingsDocument settings,
        List<WarrantyBackupDocument> warranties,
        List<StickyNoteBackupDocument> stickyNotes,
        List<ChecklistBackupDocument> checklists,
        List<EquipmentBackupDocument> equipment,
        List<NotePageBackupDocument> notePages,
        List<NotePictureBackupDocument> notePictures,
        List<NoteDrawingBackupDocument> noteDrawings) {

    public record TaskDocument(
            UUID id,
            String title,
            String description,
            DueDocument due,
            RecurrenceDocument recurrence,
            ReminderDocument reminder,
            ScheduleDocument schedule,
            boolean finished,
            LocalDate trashedOn) {}

    public record DueDocument(LocalDate date, LocalTime time) {}

    public record RecurrenceDocument(
            RecurrenceKind kind, Integer everyCount, PeriodUnit everyUnit, Boolean quietAtNight) {}

    public record ReminderDocument(
            int beforeCount,
            PeriodUnit beforeUnit,
            Integer repeatEveryDays,
            Integer beforeMinutes,
            Integer repeatEveryMinutes,
            Boolean important) {}

    public record ScheduleDocument(LocalDate scheduledOn, int dayOfMonth) {}

    public record CompletionDocument(
            UUID id,
            UUID taskId,
            LocalDate doneOn,
            Instant recordedAt,
            DueDocument due,
            ScheduleDocument schedule,
            LocalDate forgottenOn) {}

    public record SettingsDocument(LocalTime reminderHour, boolean desktopNotices, QuietHoursDocument quietHours) {}

    public record QuietHoursDocument(boolean on, LocalTime from, LocalTime to) {}
}
