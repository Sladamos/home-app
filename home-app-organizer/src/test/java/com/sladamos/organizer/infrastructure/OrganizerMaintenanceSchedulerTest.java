package com.sladamos.organizer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.organizer.application.backup.OrganizerBackupFormat;
import com.sladamos.organizer.application.backup.OrganizerBackupService;
import com.sladamos.organizer.application.checklist.ChecklistViewMapper;
import com.sladamos.organizer.application.checklist.OrganizerChecklistTrashService;
import com.sladamos.organizer.application.equipment.EquipmentViewMapper;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentTrashService;
import com.sladamos.organizer.application.note.OrganizerStickyNoteTrashService;
import com.sladamos.organizer.application.note.StickyNoteViewMapper;
import com.sladamos.organizer.application.page.NotePageViewMapper;
import com.sladamos.organizer.application.page.OrganizerNoteDrawingService;
import com.sladamos.organizer.application.page.OrganizerNotePageTrashService;
import com.sladamos.organizer.application.page.OrganizerNotePictureService;
import com.sladamos.organizer.application.task.OrganizerHistoryService;
import com.sladamos.organizer.application.task.OrganizerTrashService;
import com.sladamos.organizer.application.task.TaskViewMapper;
import com.sladamos.organizer.application.warranty.OrganizerWarrantyTrashService;
import com.sladamos.organizer.application.warranty.WarrantyViewMapper;
import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistDetails;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistItems;
import com.sladamos.organizer.domain.checklist.ChecklistKind;
import com.sladamos.organizer.domain.checklist.ChecklistName;
import com.sladamos.organizer.domain.checklist.ChecklistRepository;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentDescription;
import com.sladamos.organizer.domain.equipment.EquipmentDetails;
import com.sladamos.organizer.domain.equipment.EquipmentFacts;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentModel;
import com.sladamos.organizer.domain.equipment.EquipmentName;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoStorage;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import com.sladamos.organizer.domain.note.NoteColour;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteContent;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteRepository;
import com.sladamos.organizer.domain.note.StickyNoteState;
import com.sladamos.organizer.domain.page.DrawingPoint;
import com.sladamos.organizer.domain.page.DrawingStroke;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.NoteDrawingRepository;
import com.sladamos.organizer.domain.page.NoteDrawingStorage;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageContentRepository;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePagePlace;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePageState;
import com.sladamos.organizer.domain.page.NotePageTitle;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import com.sladamos.organizer.domain.page.NotePictureRepository;
import com.sladamos.organizer.domain.page.NotePictureStorage;
import com.sladamos.organizer.domain.page.StrokeColour;
import com.sladamos.organizer.domain.page.StrokeShape;
import com.sladamos.organizer.domain.page.StrokeStyle;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.ProofKind;
import com.sladamos.organizer.domain.warranty.ProofName;
import com.sladamos.organizer.domain.warranty.ProofStorage;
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
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupFolder;
import com.sladamos.organizer.infrastructure.manual.LocalManuals;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@Transactional
class OrganizerMaintenanceSchedulerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T03:35:00Z"), ZoneOffset.UTC);

    @TempDir
    private Path folder;

    @Autowired
    private OrganizerContentsRepository organizerContentsRepository;

    @Autowired
    private OrganizerBackupFormat organizerBackupFormat;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskCompletionRepository taskCompletionRepository;

    @Autowired
    private WarrantyRepository warrantyRepository;

    @Autowired
    private WarrantyProofRepository warrantyProofRepository;

    @Autowired
    private StickyNoteRepository stickyNoteRepository;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private NotePageRepository notePageRepository;

    @Autowired
    private NotePageContentRepository notePageContentRepository;

    @Autowired
    private NotePictureRepository notePictureRepository;

    @Autowired
    private NoteDrawingRepository noteDrawingRepository;

    @Autowired
    private NoteDrawingStorage noteDrawingStorage;

    private final RecordedNotePictureStorage notePictureStorage = new RecordedNotePictureStorage();

    private final RecordedEquipmentPhotoStorage equipmentPhotoStorage = new RecordedEquipmentPhotoStorage();

    private final RecordedProofStorage proofStorage = new RecordedProofStorage();

    private TaskId expired;
    private TaskId recent;

    @BeforeEach
    void putTwoTasksInTheTrash() {
        taskRepository.all().stream().map(Task::id).forEach(taskRepository::remove);
        expired = trashedOn(LocalDate.of(2026, 11, 17));
        recent = trashedOn(LocalDate.of(2026, 11, 18));
    }

    private TaskId trashedOn(LocalDate day) {
        TaskId id = new TaskId(UUID.randomUUID());
        TaskDetails details = new TaskDetails(new TaskTitle("Kurtka"), new TaskDescription(""));
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.empty(), once, Optional.empty());
        Task task = new Task(id, details, timing).trashed(day);
        taskRepository.save(task);
        return id;
    }

    private void runMaintenanceKeepingIn(Path directory) {
        OrganizerBackupService organizerBackupService = new OrganizerBackupService(
                organizerContentsRepository, organizerBackupFormat, new OrganizerBackupFolder(directory), clock);
        OrganizerTrashService organizerTrashService =
                new OrganizerTrashService(taskRepository, new TaskViewMapper(), clock);
        OrganizerWarrantyTrashService organizerWarrantyTrashService = new OrganizerWarrantyTrashService(
                warrantyRepository, warrantyProofRepository, proofStorage, new WarrantyViewMapper(), clock);
        OrganizerStickyNoteTrashService organizerStickyNoteTrashService =
                new OrganizerStickyNoteTrashService(stickyNoteRepository, new StickyNoteViewMapper(), clock);
        OrganizerNotePageTrashService organizerNotePageTrashService =
                new OrganizerNotePageTrashService(notePageRepository, new NotePageViewMapper(), clock);
        OrganizerNoteDrawingService organizerNoteDrawingService =
                new OrganizerNoteDrawingService(noteDrawingRepository, noteDrawingStorage, clock);
        OrganizerNotePictureService organizerNotePictureService =
                new OrganizerNotePictureService(notePictureRepository, notePictureStorage, clock);
        OrganizerEquipmentTrashService organizerEquipmentTrashService = new OrganizerEquipmentTrashService(
                equipmentRepository,
                equipmentPhotoStorage,
                new LocalManuals(folder.resolve("manuals")),
                new EquipmentViewMapper(),
                clock);
        OrganizerHistoryService organizerHistoryService =
                new OrganizerHistoryService(taskRepository, taskCompletionRepository, new TaskViewMapper(), clock);
        OrganizerChecklistTrashService organizerChecklistTrashService =
                new OrganizerChecklistTrashService(checklistRepository, new ChecklistViewMapper(), clock);
        new OrganizerMaintenanceScheduler(
                        organizerBackupService,
                        organizerTrashService,
                        organizerHistoryService,
                        organizerWarrantyTrashService,
                        organizerEquipmentTrashService,
                        new OrganizerNoteMaintenance(
                                organizerStickyNoteTrashService,
                                organizerNotePageTrashService,
                                organizerNotePictureService,
                                organizerNoteDrawingService),
                        organizerChecklistTrashService)
                .runMaintenance();
    }

    @Test
    void backsUpEverythingBeforeItPurgesTasksOlderThanThirtyDays() throws IOException {
        OrganizerContents before = organizerContentsRepository.current();

        runMaintenanceKeepingIn(folder);

        byte[] content = Files.readAllBytes(folder.resolve("organizer-20261217-033500.json"));
        assertThat(organizerBackupFormat.read(content).contents()).isEqualTo(before);
        assertThat(taskRepository.findById(expired)).isEmpty();
        assertThat(taskRepository.findById(recent)).isPresent();
    }

    @Test
    void purgesOldWarrantiesWithTheirFiles() {
        Warranty old = warrantyTrashedOn(LocalDate.of(2026, 11, 17));
        Warranty fresh = warrantyTrashedOn(LocalDate.of(2026, 11, 18));

        runMaintenanceKeepingIn(folder);

        assertThat(warrantyRepository.findById(old.id())).isEmpty();
        assertThat(warrantyRepository.findById(fresh.id())).isPresent();
        assertThat(proofStorage.removed).extracting(WarrantyProof::warrantyId).containsExactly(old.id());
    }

    @Test
    void keepsAnOldWarrantyWhileItsFilesCannotBeRemoved() {
        Warranty old = warrantyTrashedOn(LocalDate.of(2026, 11, 17));
        proofStorage.unavailable = true;

        runMaintenanceKeepingIn(folder);

        assertThat(warrantyRepository.findById(old.id())).isPresent();
        assertThat(taskRepository.findById(expired)).isEmpty();
    }

    @Test
    void purgesOldEquipmentWithItsPhoto() {
        Equipment old = equipmentTrashedOn(LocalDate.of(2026, 11, 17));
        Equipment fresh = equipmentTrashedOn(LocalDate.of(2026, 11, 18));

        runMaintenanceKeepingIn(folder);

        assertThat(equipmentRepository.findById(old.id())).isEmpty();
        assertThat(equipmentRepository.findById(fresh.id())).isPresent();
        assertThat(equipmentPhotoStorage.removed).containsExactly(old.photoId().orElseThrow());
    }

    @Test
    void keepsOldEquipmentWhileItsPhotoCannotBeRemoved() {
        Equipment old = equipmentTrashedOn(LocalDate.of(2026, 11, 17));
        equipmentPhotoStorage.unavailable = true;

        runMaintenanceKeepingIn(folder);

        assertThat(equipmentRepository.findById(old.id())).isPresent();
        assertThat(taskRepository.findById(expired)).isEmpty();
    }

    private Equipment equipmentTrashedOn(LocalDate day) {
        EquipmentFacts facts = new EquipmentFacts(new EquipmentDescription(""), Optional.empty(), Optional.empty());
        EquipmentDetails details = new EquipmentDetails(new EquipmentName("Pralka"), new EquipmentModel("", ""), facts);
        Equipment equipment = new Equipment(new EquipmentId(UUID.randomUUID()), details)
                .withPhoto(new EquipmentPhotoId(UUID.randomUUID()))
                .trashed(day);
        equipmentRepository.save(equipment);
        return equipment;
    }

    private static final class RecordedEquipmentPhotoStorage implements EquipmentPhotoStorage {

        private final List<EquipmentPhotoId> removed = new ArrayList<>();
        private boolean unavailable;

        @Override
        public void store(EquipmentPhotoId id, PhotoContent content) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<byte[]> load(EquipmentPhotoId id) {
            return Optional.empty();
        }

        @Override
        public void remove(EquipmentPhotoId id) {
            if (unavailable) {
                throw new OrganizerStorageException("organizer.proof.storage", new IOException("no network"));
            }
            removed.add(id);
        }
    }

    @Test
    void purgesOldStickyNotes() {
        StickyNoteId old = stickyNoteTrashedOn(LocalDate.of(2026, 11, 17));
        StickyNoteId fresh = stickyNoteTrashedOn(LocalDate.of(2026, 11, 18));

        runMaintenanceKeepingIn(folder);

        assertThat(stickyNoteRepository.findById(old)).isEmpty();
        assertThat(stickyNoteRepository.findById(fresh)).isPresent();
    }

    @Test
    void purgesOldLists() {
        ChecklistId old = checklistTrashedOn(LocalDate.of(2026, 11, 17));
        ChecklistId fresh = checklistTrashedOn(LocalDate.of(2026, 11, 18));

        runMaintenanceKeepingIn(folder);

        assertThat(checklistRepository.findById(old)).isEmpty();
        assertThat(checklistRepository.findById(fresh)).isPresent();
    }

    private ChecklistId checklistTrashedOn(LocalDate day) {
        ChecklistId id = new ChecklistId(UUID.randomUUID());
        ChecklistDetails details = new ChecklistDetails(new ChecklistName("Zakupy"), ChecklistKind.ONE_TIME);
        Checklist checklist = new Checklist(id, details, new ChecklistItems(List.of())).trashed(day);
        checklistRepository.save(checklist);
        return id;
    }

    @Test
    void purgesOldNotePagesAndPicturesNobodyUses() {
        LocalDate yesterday = LocalDate.of(2026, 12, 16);
        NotePictureId used = pictureAddedOn(LocalDate.of(2026, 11, 1));
        NotePictureId orphaned = pictureAddedOn(LocalDate.of(2026, 11, 1));
        NotePictureId justAdded = pictureAddedOn(yesterday);
        NotePageId old = pageWith(orphaned.value(), Optional.of(LocalDate.of(2026, 11, 17)));
        NotePageId recentlyTrashed = pageWith(used.value(), Optional.of(LocalDate.of(2026, 11, 18)));

        runMaintenanceKeepingIn(folder);

        assertThat(notePageRepository.findById(old)).isEmpty();
        assertThat(notePageRepository.findById(recentlyTrashed)).isPresent();
        assertThat(notePictureStorage.removed).containsExactly(orphaned);
        assertThat(notePictureRepository.contains(orphaned)).isFalse();
        assertThat(notePictureRepository.contains(used)).isTrue();
        assertThat(notePictureRepository.contains(justAdded)).isTrue();
    }

    @Test
    void remembersAnUnusedPictureWhileItsFileCannotBeRemoved() {
        NotePictureId orphaned = pictureAddedOn(LocalDate.of(2026, 11, 1));
        notePictureStorage.unavailable = true;

        runMaintenanceKeepingIn(folder);

        assertThat(notePictureRepository.contains(orphaned)).isTrue();
    }

    @Test
    void removesDrawingsThatNoPageUsesAfterADay() {
        LocalDate longAgo = LocalDate.of(2026, 11, 1);
        NoteDrawingId used = drawingAddedOn(longAgo);
        NoteDrawingId orphaned = drawingAddedOn(longAgo);
        NoteDrawingId justAdded = drawingAddedOn(LocalDate.of(2026, 12, 16));
        pageWith(used.value(), Optional.empty());

        runMaintenanceKeepingIn(folder);

        assertThat(noteDrawingRepository.contains(orphaned)).isFalse();
        assertThat(noteDrawingStorage.load(orphaned)).isEmpty();
        assertThat(noteDrawingRepository.contains(used)).isTrue();
        assertThat(noteDrawingStorage.load(used)).isPresent();
        assertThat(noteDrawingRepository.contains(justAdded)).isTrue();
    }

    private NoteDrawingId drawingAddedOn(LocalDate day) {
        NoteDrawingId id = new NoteDrawingId(UUID.randomUUID());
        StrokeStyle ink = new StrokeStyle(StrokeColour.INK, 3);
        DrawingStroke dot = new DrawingStroke(StrokeShape.PEN, ink, List.of(new DrawingPoint(1, 1)));
        noteDrawingRepository.save(new NoteDrawing(id, day));
        noteDrawingStorage.store(id, new NoteDrawingContent(List.of(dot)));
        return id;
    }

    private NotePictureId pictureAddedOn(LocalDate day) {
        NotePictureId id = new NotePictureId(UUID.randomUUID());
        notePictureRepository.save(new NotePicture(id, day));
        return id;
    }

    private NotePageId pageWith(UUID fileId, Optional<LocalDate> trashedOn) {
        NotePageId id = new NotePageId(UUID.randomUUID());
        NotePagePlace place = new NotePagePlace(Optional.empty(), 0);
        NotePageState state = new NotePageState(false, trashedOn);
        notePageRepository.save(new NotePage(id, new NotePageTitle("Remont"), place, state));
        String json = "{\"type\":\"doc\",\"content\":[{\"type\":\"picture\",\"attrs\":{\"id\":\"" + fileId + "\"}}]}";
        notePageContentRepository.save(new NotePageContent(id, new NotePageDocument(json, ""), 1));
        return id;
    }

    private static final class RecordedNotePictureStorage implements NotePictureStorage {

        private final List<NotePictureId> removed = new ArrayList<>();
        private boolean unavailable;

        @Override
        public void store(NotePictureId id, PhotoContent content) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<byte[]> load(NotePictureId id) {
            return Optional.empty();
        }

        @Override
        public void remove(NotePictureId id) {
            if (unavailable) {
                throw new OrganizerStorageException("organizer.proof.storage", new IOException("no network"));
            }
            removed.add(id);
        }
    }

    private StickyNoteId stickyNoteTrashedOn(LocalDate day) {
        StickyNoteId id = new StickyNoteId(UUID.randomUUID());
        StickyNoteContent content = new StickyNoteContent("Pudełko", NoteColour.BLUE);
        StickyNoteState state = new StickyNoteState(0, day, Optional.of(day));
        stickyNoteRepository.save(new StickyNote(id, content, state));
        return id;
    }

    private Warranty warrantyTrashedOn(LocalDate day) {
        WarrantyDetails details = new WarrantyDetails(
                new WarrantyName("Pralka"), new WarrantyPurchase("", Optional.empty()), new WarrantyDescription(""));
        WarrantyTerm term = new WarrantyTerm(LocalDate.of(2027, 1, 5), Optional.empty());
        Warranty warranty = new Warranty(new WarrantyId(UUID.randomUUID()), details, term).trashed(day);
        warrantyRepository.save(warranty);
        ProofId proofId = new ProofId(UUID.randomUUID());
        WarrantyProof proof = new WarrantyProof(proofId, warranty.id(), new ProofName("paragon.jpg"), ProofKind.JPEG);
        warrantyProofRepository.save(proof);
        return warranty;
    }

    private static final class RecordedProofStorage implements ProofStorage {

        private final List<WarrantyProof> removed = new ArrayList<>();
        private boolean unavailable;

        @Override
        public void store(WarrantyProof proof, ProofContent content) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<byte[]> load(WarrantyProof proof) {
            return Optional.empty();
        }

        @Override
        public void remove(WarrantyProof proof) {
            if (unavailable) {
                throw new OrganizerStorageException("organizer.proof.storage", new IOException("no network"));
            }
            removed.add(proof);
        }
    }

    @Test
    void purgesNothingWhenTheBackupFails() throws IOException {
        Path file = Files.writeString(folder.resolve("taken"), "a file, not a folder");

        runMaintenanceKeepingIn(file);

        assertThat(taskRepository.findById(expired)).isPresent();
    }
}
