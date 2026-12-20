package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistRepository;
import com.sladamos.organizer.domain.contents.EquipmentContents;
import com.sladamos.organizer.domain.contents.NoteContents;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import com.sladamos.organizer.domain.contents.WarrantyContents;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryRepository;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyProofRepository;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaOrganizerContentsRepository implements OrganizerContentsRepository {

    private static final List<String> STATEMENTS_CLEARING_TABLES = List.of(
            "DELETE FROM organizer.note_page_content",
            "DELETE FROM organizer.note_page",
            "DELETE FROM organizer.note_picture",
            "DELETE FROM organizer.sticky_note",
            "DELETE FROM organizer.checklist_item",
            "DELETE FROM organizer.checklist",
            "DELETE FROM organizer.shown_warranty_reminder",
            "DELETE FROM organizer.warranty_proof",
            "DELETE FROM organizer.warranty",
            "DELETE FROM organizer.equipment_entry",
            "DELETE FROM organizer.equipment",
            "DELETE FROM organizer.shown_reminder",
            "DELETE FROM organizer.task_completion",
            "DELETE FROM organizer.task");

    private final EntityManager entityManager;
    private final TaskRepository taskRepository;
    private final TaskCompletionRepository taskCompletionRepository;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentEntryRepository equipmentEntryRepository;
    private final WarrantyRepository warrantyRepository;
    private final WarrantyProofRepository warrantyProofRepository;
    private final NoteContentsTables noteContentsTables;
    private final ChecklistRepository checklistRepository;
    private final ReminderSettingsRepository reminderSettingsRepository;

    public JpaOrganizerContentsRepository(
            EntityManager entityManager,
            TaskRepository taskRepository,
            TaskCompletionRepository taskCompletionRepository,
            EquipmentRepository equipmentRepository,
            EquipmentEntryRepository equipmentEntryRepository,
            WarrantyRepository warrantyRepository,
            WarrantyProofRepository warrantyProofRepository,
            NoteContentsTables noteContentsTables,
            ChecklistRepository checklistRepository,
            ReminderSettingsRepository reminderSettingsRepository) {
        this.entityManager = entityManager;
        this.taskRepository = taskRepository;
        this.taskCompletionRepository = taskCompletionRepository;
        this.equipmentRepository = equipmentRepository;
        this.equipmentEntryRepository = equipmentEntryRepository;
        this.warrantyRepository = warrantyRepository;
        this.warrantyProofRepository = warrantyProofRepository;
        this.noteContentsTables = noteContentsTables;
        this.checklistRepository = checklistRepository;
        this.reminderSettingsRepository = reminderSettingsRepository;
    }

    @Override
    public OrganizerContents current() {
        List<Task> tasks = taskRepository.all();
        List<TaskCompletion> completions = taskCompletionRepository.all();
        List<Equipment> equipment = equipmentRepository.all();
        List<EquipmentEntry> entries = equipmentEntryRepository.allFromNewest();
        EquipmentContents equipmentContents = new EquipmentContents(equipment, entries);
        List<Warranty> warranties = warrantyRepository.all();
        List<WarrantyProof> proofs = warrantyProofRepository.all();
        WarrantyContents warrantyContents = new WarrantyContents(warranties, proofs);
        NoteContents notes = noteContentsTables.current();
        List<Checklist> checklists = checklistRepository.allFromOldest();
        ReminderSettings settings = reminderSettingsRepository.current();
        return new OrganizerContents(
                tasks, completions, equipmentContents, warrantyContents, notes, checklists, settings);
    }

    @Override
    public void replace(OrganizerContents contents) {
        entityManager.flush();
        STATEMENTS_CLEARING_TABLES.forEach(
                statement -> entityManager.createNativeQuery(statement).executeUpdate());
        entityManager.clear();
        contents.tasks().forEach(taskRepository::save);
        contents.completions().forEach(taskCompletionRepository::save);
        contents.equipment().equipment().forEach(equipmentRepository::save);
        contents.equipment().entries().reversed().forEach(equipmentEntryRepository::save);
        contents.warranties().warranties().forEach(warrantyRepository::save);
        contents.warranties().proofs().forEach(warrantyProofRepository::save);
        noteContentsTables.fill(contents.notes());
        contents.checklists().forEach(checklistRepository::save);
        reminderSettingsRepository.save(contents.settings());
        entityManager.flush();
    }
}
