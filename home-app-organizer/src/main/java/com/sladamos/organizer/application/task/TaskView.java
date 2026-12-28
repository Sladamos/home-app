package com.sladamos.organizer.application.task;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Schema(
        name = "OrganizerTaskView",
        requiredProperties = {"id", "title", "description", "recurrence", "finished"})
public record TaskView(
        UUID id,
        String title,
        String description,
        DueView due,
        RecurrenceView recurrence,
        ReminderView reminder,
        LocalDate scheduledOn,
        Integer scheduledDayOfMonth,
        LocalDate nextDateIfDoneToday,
        LocalTime nextTimeIfDoneNow,
        boolean finished) {}
