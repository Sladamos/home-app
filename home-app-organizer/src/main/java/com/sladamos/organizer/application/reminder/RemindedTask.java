package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.task.TaskDue;

public record RemindedTask(String title, TaskDue due) {}
