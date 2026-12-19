package com.sladamos.organizer.domain.contents;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record OrganizerContents(
        List<Task> tasks,
        List<TaskCompletion> completions,
        EquipmentContents equipment,
        WarrantyContents warranties,
        List<StickyNote> stickyNotes,
        ReminderSettings settings) {

    public OrganizerContents {
        tasks = List.copyOf(tasks);
        completions = List.copyOf(completions);
        stickyNotes = List.copyOf(stickyNotes);
        Set<TaskId> taskIds = tasks.stream().map(Task::id).collect(Collectors.toSet());
        boolean allKnown = completions.stream().map(TaskCompletion::taskId).allMatch(taskIds::contains);
        boolean complete = equipment != null && warranties != null && settings != null;
        if (!allKnown || !complete || !warranties.warranties().stream().allMatch(equipment::hasEquipmentOf)) {
            throw new InvalidOrganizerValueException("organizer.validation.contents");
        }
    }
}
