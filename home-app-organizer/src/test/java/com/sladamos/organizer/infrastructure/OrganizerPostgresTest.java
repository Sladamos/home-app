package com.sladamos.organizer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistDetails;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistItem;
import com.sladamos.organizer.domain.checklist.ChecklistItemId;
import com.sladamos.organizer.domain.checklist.ChecklistItemState;
import com.sladamos.organizer.domain.checklist.ChecklistItemText;
import com.sladamos.organizer.domain.checklist.ChecklistItems;
import com.sladamos.organizer.domain.checklist.ChecklistKind;
import com.sladamos.organizer.domain.checklist.ChecklistName;
import com.sladamos.organizer.domain.checklist.ChecklistRepository;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import com.sladamos.organizer.domain.equipment.EntryText;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentDescription;
import com.sladamos.organizer.domain.equipment.EquipmentDetails;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentEntryRepository;
import com.sladamos.organizer.domain.equipment.EquipmentFacts;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentModel;
import com.sladamos.organizer.domain.equipment.EquipmentName;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sladamos.organizer.domain.note.NoteColour;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteContent;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteRepository;
import com.sladamos.organizer.domain.note.StickyNoteState;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageContentRepository;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageMatch;
import com.sladamos.organizer.domain.page.NotePagePlace;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePageTitle;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import com.sladamos.organizer.domain.page.NotePictureRepository;
import com.sladamos.organizer.domain.page.SearchedWords;
import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.CompletionTime;
import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.ProofKind;
import com.sladamos.organizer.domain.warranty.ProofName;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyDescription;
import com.sladamos.organizer.domain.warranty.WarrantyDetails;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyName;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyProofRepository;
import com.sladamos.organizer.domain.warranty.WarrantyPurchase;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import com.sladamos.organizer.domain.warranty.WarrantyTerm;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionOperations;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(classes = HomeApp.class)
@Testcontainers
class OrganizerPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final LocalDate DECEMBER_15 = LocalDate.of(2026, 12, 15);

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskCompletionRepository taskCompletionRepository;

    @Autowired
    private OrganizerContentsRepository organizerContentsRepository;

    @Autowired
    private WarrantyRepository warrantyRepository;

    @Autowired
    private WarrantyProofRepository warrantyProofRepository;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private StickyNoteRepository stickyNoteRepository;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private EquipmentEntryRepository equipmentEntryRepository;

    @Autowired
    private NotePageRepository notePageRepository;

    @Autowired
    private NotePageContentRepository notePageContentRepository;

    @Autowired
    private NotePictureRepository notePictureRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionOperations transactionOperations;

    private Task savedTask() {
        TaskDetails details = new TaskDetails(new TaskTitle("Zapłacić za prąd"), new TaskDescription("opis"));
        TaskDue due = new TaskDue(DECEMBER_15, Optional.of(LocalTime.of(18, 0)));
        Interval everyTwoMonths = new Interval(2, PeriodUnit.MONTH);
        TaskRecurrence recurrence = new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(everyTwoMonths));
        TaskReminder reminder = new TaskReminder(new ReminderLead(3, PeriodUnit.DAY), Optional.of(1));
        TaskTiming timing = new TaskTiming(Optional.of(due), recurrence, Optional.of(reminder));
        Task task = new Task(new TaskId(UUID.randomUUID()), details, timing);
        taskRepository.save(task);
        return task;
    }

    private Equipment savedEquipment() {
        ManualLink link = new ManualLink("https://example.com/pralka.pdf");
        EquipmentFacts facts =
                new EquipmentFacts(new EquipmentDescription("opis"), Optional.of(DECEMBER_15), Optional.of(link));
        EquipmentDetails details =
                new EquipmentDetails(new EquipmentName("Pralka"), new EquipmentModel("Bosch", "FD 05"), facts);
        Equipment equipment = new Equipment(new EquipmentId(UUID.randomUUID()), details)
                .withPhoto(new EquipmentPhotoId(UUID.randomUUID()));
        equipmentRepository.save(equipment);
        for (String text : List.of("Filtr", "Uszczelka")) {
            EquipmentEntryId entryId = new EquipmentEntryId(UUID.randomUUID());
            equipmentEntryRepository.save(
                    new EquipmentEntry(entryId, equipment.id(), DECEMBER_15, new EntryText(text)));
        }
        return equipment;
    }

    private void saveChecklist() {
        ChecklistItem item = new ChecklistItem(
                new ChecklistItemId(UUID.randomUUID()),
                new ChecklistItemText("Klapki"),
                new ChecklistItemState(0, true));
        ChecklistDetails details = new ChecklistDetails(new ChecklistName("Na basen"), ChecklistKind.REUSABLE);
        ChecklistItems items = new ChecklistItems(List.of(item));
        checklistRepository.save(new Checklist(new ChecklistId(UUID.randomUUID()), details, items));
    }

    private NotePageId saveNotePageWithSubpageAndPicture() {
        NotePictureId pictureId = new NotePictureId(UUID.randomUUID());
        notePictureRepository.save(new NotePicture(pictureId, DECEMBER_15));
        String json = "{\"type\":\"doc\",\"content\":[{\"attrs\":{\"id\":\"" + pictureId.value() + "\"}}]}";
        Optional<NotePageId> parentId = Optional.empty();
        for (String title : List.of("Remont", "Łazienka")) {
            NotePageId id = new NotePageId(UUID.randomUUID());
            NotePagePlace place = new NotePagePlace(parentId, 0);
            notePageRepository.save(new NotePage(id, new NotePageTitle(title), place));
            NotePageDocument document = new NotePageDocument(json, "Płytki DO ŁAZIENKI");
            notePageContentRepository.save(new NotePageContent(id, document, 1));
            parentId = Optional.of(id);
        }
        return parentId.orElseThrow();
    }

    @Test
    void findsNotePagesAndUnusedPicturesOnPostgres() {
        OrganizerContents empty = organizerContentsRepository.current();
        NotePageId bathroom = saveNotePageWithSubpageAndPicture();
        NotePictureId unused = new NotePictureId(UUID.randomUUID());
        notePictureRepository.save(new NotePicture(unused, DECEMBER_15));

        assertThat(notePageContentRepository.matching(new SearchedWords("lazienki")))
                .hasSize(2);
        assertThat(notePageContentRepository.matching(new SearchedWords("ŁAZIENKA")))
                .extracting(NotePageMatch::pageId)
                .containsExactly(bathroom);
        assertThat(notePictureRepository.unusedAddedBefore(DECEMBER_15.plusDays(1)))
                .extracting(NotePicture::id)
                .containsExactly(unused);

        replaceInTransaction(empty);
    }

    private void replaceInTransaction(OrganizerContents contents) {
        transactionOperations.executeWithoutResult(status -> organizerContentsRepository.replace(contents));
    }

    @Test
    void keepsATaskOnPostgres() {
        Task saved = savedTask();

        assertThat(taskRepository.findById(saved.id())).contains(saved);
        Task trashed = saved.trashed(DECEMBER_15);
        taskRepository.save(trashed);
        assertThat(taskRepository.trashed()).contains(trashed);
        assertThat(taskRepository.active()).doesNotContain(trashed);
        taskRepository.remove(saved.id());
        assertThat(taskRepository.findById(saved.id())).isEmpty();
    }

    @Test
    void replacesEverythingOnPostgres() {
        OrganizerContents empty = organizerContentsRepository.current();
        Task task = savedTask();
        CompletionTime time = new CompletionTime(DECEMBER_15, Instant.parse("2026-12-15T17:00:00Z"));
        TaskCompletion completion = task.completion(new CompletionId(UUID.randomUUID()), time);
        taskCompletionRepository.save(completion);
        Equipment equipment = savedEquipment();
        WarrantyDetails details = new WarrantyDetails(
                new WarrantyName("Pralka"),
                new WarrantyPurchase("x-kom", Optional.empty()),
                new WarrantyDescription(""),
                Optional.of(equipment.id()));
        ReminderLead monthBefore = new ReminderLead(1, PeriodUnit.MONTH);
        WarrantyTerm term = new WarrantyTerm(DECEMBER_15, Optional.of(monthBefore));
        Warranty warranty = new Warranty(new WarrantyId(UUID.randomUUID()), details, term);
        warrantyRepository.save(warranty);
        ProofId proofId = new ProofId(UUID.randomUUID());
        warrantyProofRepository.save(
                new WarrantyProof(proofId, warranty.id(), new ProofName("faktura.pdf"), ProofKind.PDF));
        StickyNoteContent content = new StickyNoteContent("Książka u babci", NoteColour.YELLOW);
        StickyNoteState state = new StickyNoteState(-3, DECEMBER_15, Optional.of(DECEMBER_15));
        stickyNoteRepository.save(new StickyNote(new StickyNoteId(UUID.randomUUID()), content, state));
        saveNotePageWithSubpageAndPicture();
        saveChecklist();
        OrganizerContents filled = organizerContentsRepository.current();

        replaceInTransaction(empty);
        assertThat(organizerContentsRepository.current()).isEqualTo(empty);
        replaceInTransaction(filled);
        assertThat(organizerContentsRepository.current()).isEqualTo(filled);

        replaceInTransaction(empty);
    }

    @Test
    void protectsEveryOrganizerTableFromThePublicApiOfTheCloud() {
        List<String> unprotected = jdbcTemplate.queryForList(
                "SELECT tablename FROM pg_tables WHERE NOT rowsecurity"
                        + " AND (schemaname = 'organizer' OR tablename = 'flyway_organizer_history')",
                String.class);
        Integer tables = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_tables WHERE schemaname = 'organizer'", Integer.class);

        assertThat(tables).isPositive();
        assertThat(unprotected).isEmpty();
    }
}
