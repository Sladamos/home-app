package com.sladamos.organizer.application.reminder;

import java.util.List;

public record WaitingReminders(List<RemindedTask> tasks, List<RemindedWarranty> warranties) {

    public WaitingReminders {
        tasks = List.copyOf(tasks);
        warranties = List.copyOf(warranties);
    }

    public int count() {
        return tasks.size() + warranties.size();
    }
}
