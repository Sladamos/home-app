package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.DueRequest;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.task.TaskDue;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OrganizerDueRequestMapper {

    public Optional<TaskDue> optionalDue(DueRequest request) {
        if (request == null) {
            return Optional.empty();
        }
        return Optional.of(due(request));
    }

    public TaskDue due(DueRequest request) {
        if (request == null || request.date() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.due");
        }
        return new TaskDue(request.date(), Optional.ofNullable(request.time()));
    }
}
