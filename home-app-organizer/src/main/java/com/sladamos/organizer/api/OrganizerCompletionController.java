package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PatchCompletionRequest;
import com.sladamos.organizer.api.request.PutCompletionRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.task.CompleteTaskCommand;
import com.sladamos.organizer.application.task.CompletionKey;
import com.sladamos.organizer.application.task.CompletionView;
import com.sladamos.organizer.application.task.ForgetCompletionCommand;
import com.sladamos.organizer.application.task.OrganizerCompletionService;
import com.sladamos.organizer.application.task.OrganizerHistoryService;
import com.sladamos.organizer.application.task.OrganizerTaskService;
import com.sladamos.organizer.application.task.TaskView;
import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.TaskId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer completions")
public class OrganizerCompletionController {

    private final OrganizerCompletionService organizerCompletionService;
    private final OrganizerHistoryService organizerHistoryService;
    private final OrganizerTaskService organizerTaskService;
    private final OrganizerCompletionRequestMapper organizerCompletionRequestMapper;

    public OrganizerCompletionController(
            OrganizerCompletionService organizerCompletionService,
            OrganizerHistoryService organizerHistoryService,
            OrganizerTaskService organizerTaskService,
            OrganizerCompletionRequestMapper organizerCompletionRequestMapper) {
        this.organizerCompletionService = organizerCompletionService;
        this.organizerHistoryService = organizerHistoryService;
        this.organizerTaskService = organizerTaskService;
        this.organizerCompletionRequestMapper = organizerCompletionRequestMapper;
    }

    @GetMapping("/completions")
    public List<CompletionView> organizerCompletions() {
        return organizerCompletionService.all();
    }

    @DeleteMapping("/completions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "The history from before this day is gone; tasks stay as they were")
    public void clearOrganizerHistory(@RequestParam LocalDate doneBefore) {
        organizerHistoryService.clearBefore(doneBefore);
    }

    @PutMapping("/tasks/{taskId}/completions/{id}")
    @ApiResponse(responseCode = "201", description = "The task was done; it is finished or waits for its next date")
    @ApiResponse(responseCode = "200", description = "This completion was already saved; nothing changed")
    @ApiResponse(responseCode = "422", description = "The task is already finished")
    public ResponseEntity<TaskView> putOrganizerCompletion(
            @PathVariable UUID taskId, @PathVariable UUID id, @RequestBody PutCompletionRequest request) {
        CompletionKey key = new CompletionKey(new TaskId(taskId), new CompletionId(id));
        CompleteTaskCommand command = organizerCompletionRequestMapper.completeTaskCommand(key, request);
        PutOutcome outcome = organizerCompletionService.complete(command);
        TaskView view = organizerTaskService.task(key.taskId());
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/tasks/{taskId}/completions/{id}")
    @ApiResponse(
            responseCode = "200",
            description = "The completion left the history or came back; the task is the same")
    public CompletionView patchOrganizerCompletion(
            @PathVariable UUID taskId, @PathVariable UUID id, @RequestBody PatchCompletionRequest request) {
        CompletionKey key = new CompletionKey(new TaskId(taskId), new CompletionId(id));
        ForgetCompletionCommand command = organizerCompletionRequestMapper.forgetCompletionCommand(key, request);
        return organizerHistoryService.forget(command);
    }

    @DeleteMapping("/tasks/{taskId}/completions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The task is back as it was before this completion")
    @ApiResponse(responseCode = "422", description = "Only the newest completion of a task can be undone")
    public void deleteOrganizerCompletion(@PathVariable UUID taskId, @PathVariable UUID id) {
        CompletionKey key = new CompletionKey(new TaskId(taskId), new CompletionId(id));
        organizerCompletionService.undo(key);
    }
}
