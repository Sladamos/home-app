package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.contents.EquipmentContents;
import com.sladamos.organizer.domain.contents.NoteContents;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.WarrantyContents;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.CompletionTime;
import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.ReminderRepeat;
import com.sladamos.organizer.domain.task.ReminderStart;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskPlace;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskSchedule;
import com.sladamos.organizer.domain.task.TaskState;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.CompletionDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.DueDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.QuietHoursDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.RecurrenceDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.ReminderDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.ScheduleDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.SettingsDocument;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupDocument.TaskDocument;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OrganizerBackupDocumentMapper {

    private final WarrantyBackupDocumentMapper warrantyBackupDocumentMapper;
    private final StickyNoteBackupDocumentMapper stickyNoteBackupDocumentMapper;
    private final ChecklistBackupDocumentMapper checklistBackupDocumentMapper;
    private final EquipmentBackupDocumentMapper equipmentBackupDocumentMapper;
    private final NotePageBackupDocumentMapper notePageBackupDocumentMapper;

    public OrganizerBackupDocumentMapper(
            WarrantyBackupDocumentMapper warrantyBackupDocumentMapper,
            StickyNoteBackupDocumentMapper stickyNoteBackupDocumentMapper,
            ChecklistBackupDocumentMapper checklistBackupDocumentMapper,
            EquipmentBackupDocumentMapper equipmentBackupDocumentMapper,
            NotePageBackupDocumentMapper notePageBackupDocumentMapper) {
        this.warrantyBackupDocumentMapper = warrantyBackupDocumentMapper;
        this.stickyNoteBackupDocumentMapper = stickyNoteBackupDocumentMapper;
        this.checklistBackupDocumentMapper = checklistBackupDocumentMapper;
        this.equipmentBackupDocumentMapper = equipmentBackupDocumentMapper;
        this.notePageBackupDocumentMapper = notePageBackupDocumentMapper;
    }

    public List<WarrantyBackupDocument> warrantyDocuments(OrganizerContents contents) {
        return warrantyBackupDocumentMapper.warrantyDocuments(contents.warranties());
    }

    public List<StickyNoteBackupDocument> stickyNoteDocuments(OrganizerContents contents) {
        return stickyNoteBackupDocumentMapper.documents(contents.notes().stickyNotes());
    }

    public List<ChecklistBackupDocument> checklistDocuments(OrganizerContents contents) {
        return checklistBackupDocumentMapper.documents(contents.checklists());
    }

    public List<EquipmentBackupDocument> equipmentDocuments(OrganizerContents contents) {
        return equipmentBackupDocumentMapper.documents(contents.equipment());
    }

    public List<NotePageBackupDocument> notePageDocuments(OrganizerContents contents) {
        return notePageBackupDocumentMapper.pageDocuments(contents.notes());
    }

    public List<NoteDrawingBackupDocument> noteDrawingDocuments(OrganizerContents contents) {
        return notePageBackupDocumentMapper.drawingDocuments(contents.notes());
    }

    public List<NotePictureBackupDocument> notePictureDocuments(OrganizerContents contents) {
        return notePageBackupDocumentMapper.pictureDocuments(contents.notes());
    }

    public List<TaskDocument> taskDocuments(OrganizerContents contents) {
        return contents.tasks().stream().map(this::taskDocument).toList();
    }

    public List<CompletionDocument> completionDocuments(OrganizerContents contents) {
        return contents.completions().stream().map(this::completionDocument).toList();
    }

    public SettingsDocument settingsDocument(OrganizerContents contents) {
        ReminderSettings settings = contents.settings();
        QuietHours quietHours = settings.quietHours();
        QuietHoursDocument quietHoursDocument =
                new QuietHoursDocument(quietHours.on(), quietHours.from(), quietHours.to());
        return new SettingsDocument(settings.reminderHour(), settings.desktopNotices(), quietHoursDocument);
    }

    public OrganizerContents toContents(OrganizerBackupDocument document) {
        List<Task> tasks = document.tasks().stream().map(this::task).toList();
        List<TaskCompletion> completions =
                document.completions().stream().map(this::completion).toList();
        ReminderSettings reminderSettings = reminderSettings(document.settings());
        WarrantyContents warranties = warrantyBackupDocumentMapper.toContents(document.warranties());
        NoteContents notes = noteContents(document);
        List<Checklist> checklists = checklistBackupDocumentMapper.checklists(document.checklists());
        EquipmentContents equipment = equipmentBackupDocumentMapper.toContents(document.equipment());
        return new OrganizerContents(tasks, completions, equipment, warranties, notes, checklists, reminderSettings);
    }

    private NoteContents noteContents(OrganizerBackupDocument document) {
        List<StickyNote> stickyNotes = stickyNoteBackupDocumentMapper.stickyNotes(document.stickyNotes());
        List<NotePage> pages = notePageBackupDocumentMapper.pages(document.notePages());
        List<NotePageContent> pageContents = notePageBackupDocumentMapper.contents(document.notePages());
        List<NotePicture> pictures = notePageBackupDocumentMapper.pictures(document.notePictures());
        List<NoteDrawing> drawings = notePageBackupDocumentMapper.drawings(document.noteDrawings());
        return new NoteContents(stickyNotes, pages, pageContents, pictures, drawings);
    }

    private TaskDocument taskDocument(Task task) {
        TaskTiming timing = task.timing();
        DueDocument due = timing.due().map(this::dueDocument).orElse(null);
        Optional<Interval> interval = timing.recurrence().interval();
        RecurrenceDocument recurrence = new RecurrenceDocument(
                timing.recurrence().kind(),
                interval.map(Interval::count).orElse(null),
                interval.map(Interval::unit).orElse(null),
                timing.recurrence().quietAtNight());
        ReminderDocument reminder = timing.reminder()
                .map(known -> new ReminderDocument(
                        known.start().lead().count(),
                        known.start().lead().unit(),
                        known.repeat().everyDays().orElse(null),
                        known.start().minutesBefore().orElse(null),
                        known.repeat().everyMinutes().orElse(null),
                        known.important()))
                .orElse(null);
        ScheduleDocument schedule = task.schedule().map(this::scheduleDocument).orElse(null);
        return new TaskDocument(
                task.id().value(),
                task.details().title().value(),
                task.details().description().value(),
                due,
                recurrence,
                reminder,
                schedule,
                task.finished(),
                task.trashedOn().orElse(null));
    }

    private CompletionDocument completionDocument(TaskCompletion completion) {
        DueDocument due = completion.due().map(this::dueDocument).orElse(null);
        ScheduleDocument schedule =
                completion.place().schedule().map(this::scheduleDocument).orElse(null);
        return new CompletionDocument(
                completion.id().value(),
                completion.taskId().value(),
                completion.doneOn(),
                completion.time().recordedAt(),
                due,
                schedule,
                completion.forgottenOn().orElse(null));
    }

    private Task task(TaskDocument document) {
        TaskDetails details =
                new TaskDetails(new TaskTitle(document.title()), new TaskDescription(document.description()));
        RecurrenceDocument recurrenceDocument = Optional.ofNullable(document.recurrence())
                .orElseThrow(() -> new InvalidOrganizerValueException("organizer.validation.recurrence"));
        Optional<Interval> interval = Optional.ofNullable(recurrenceDocument.everyCount())
                .map(count -> new Interval(count, recurrenceDocument.everyUnit()));
        boolean quietAtNight = Boolean.TRUE.equals(recurrenceDocument.quietAtNight());
        TaskRecurrence recurrence = new TaskRecurrence(recurrenceDocument.kind(), interval, quietAtNight);
        Optional<TaskReminder> reminder =
                Optional.ofNullable(document.reminder()).map(this::reminder);
        TaskTiming timing = new TaskTiming(due(document.due()), recurrence, reminder);
        TaskState state = new TaskState(
                schedule(document.schedule()), document.finished(), Optional.ofNullable(document.trashedOn()));
        return new Task(new TaskId(document.id()), details, timing, state);
    }

    private TaskReminder reminder(ReminderDocument document) {
        ReminderLead lead = new ReminderLead(document.beforeCount(), document.beforeUnit());
        ReminderStart start = new ReminderStart(lead, Optional.ofNullable(document.beforeMinutes()));
        ReminderRepeat repeat = new ReminderRepeat(
                Optional.ofNullable(document.repeatEveryDays()), Optional.ofNullable(document.repeatEveryMinutes()));
        return new TaskReminder(start, repeat, Boolean.TRUE.equals(document.important()));
    }

    private ReminderSettings reminderSettings(SettingsDocument document) {
        QuietHours quietHours = Optional.ofNullable(document.quietHours())
                .map(known -> new QuietHours(known.on(), known.from(), known.to()))
                .orElseGet(QuietHours::new);
        return new ReminderSettings(document.reminderHour(), document.desktopNotices(), quietHours);
    }

    private TaskCompletion completion(CompletionDocument document) {
        CompletionTime time = new CompletionTime(document.doneOn(), document.recordedAt());
        TaskPlace place = new TaskPlace(due(document.due()), schedule(document.schedule()));
        return new TaskCompletion(
                new CompletionId(document.id()),
                new TaskId(document.taskId()),
                time,
                place,
                Optional.ofNullable(document.forgottenOn()));
    }

    private Optional<TaskDue> due(DueDocument document) {
        return Optional.ofNullable(document).map(known -> new TaskDue(known.date(), Optional.ofNullable(known.time())));
    }

    private Optional<TaskSchedule> schedule(ScheduleDocument document) {
        return Optional.ofNullable(document).map(known -> new TaskSchedule(known.scheduledOn(), known.dayOfMonth()));
    }

    private DueDocument dueDocument(TaskDue due) {
        return new DueDocument(due.date(), due.time().orElse(null));
    }

    private ScheduleDocument scheduleDocument(TaskSchedule schedule) {
        return new ScheduleDocument(schedule.scheduledOn(), schedule.dayOfMonth());
    }
}
