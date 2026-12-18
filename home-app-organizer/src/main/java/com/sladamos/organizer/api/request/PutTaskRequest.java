package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PutOrganizerTaskRequest")
public record PutTaskRequest(
        String title, String description, DueRequest due, RecurrenceRequest recurrence, ReminderRequest reminder) {}
