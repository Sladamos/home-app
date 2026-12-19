package com.sladamos.organizer.api;

import com.sladamos.organizer.application.task.ForgetCompletionCommand;
import com.sladamos.organizer.api.request.PatchCompletionRequest;
import com.sladamos.organizer.api.request.PutCompletionRequest;
import com.sladamos.organizer.application.task.CompleteTaskCommand;
import com.sladamos.organizer.application.task.CompletionKey;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.task.NextDue;
import com.sladamos.organizer.domain.task.NextDueChoice;
import com.sladamos.organizer.domain.task.TaskDue;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OrganizerCompletionRequestMapper {

    private final OrganizerDueRequestMapper organizerDueRequestMapper;

    public OrganizerCompletionRequestMapper(OrganizerDueRequestMapper organizerDueRequestMapper) {
        this.organizerDueRequestMapper = organizerDueRequestMapper;
    }

    public ForgetCompletionCommand forgetCompletionCommand(CompletionKey key, PatchCompletionRequest request) {
        boolean forgotten = Optional.ofNullable(request.forgotten())
                .orElseThrow(() -> new InvalidOrganizerValueException("organizer.validation.forgotten"));
        return new ForgetCompletionCommand(key, forgotten);
    }

    public CompleteTaskCommand completeTaskCommand(CompletionKey key, PutCompletionRequest request) {
        if (request.doneOn() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.doneOn");
        }
        NextDueChoice choice = Optional.ofNullable(request.next()).orElse(NextDueChoice.SCHEDULE);
        Optional<TaskDue> nextDue = organizerDueRequestMapper.optionalDue(request.nextDue());
        NextDue next = new NextDue(choice, nextDue);
        return new CompleteTaskCommand(key, request.doneOn(), next);
    }
}
