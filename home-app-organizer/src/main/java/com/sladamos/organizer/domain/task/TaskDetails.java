package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record TaskDetails(TaskTitle title, TaskDescription description) {

    public TaskDetails {
        if (title == null || description == null) {
            throw new InvalidOrganizerValueException("organizer.validation.title");
        }
    }
}
