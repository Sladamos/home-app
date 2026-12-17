package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutTaskDueRequest;
import com.sladamos.organizer.api.request.PutTaskRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.task.MoveTaskCommand;
import com.sladamos.organizer.application.task.OrganizerTaskService;
import com.sladamos.organizer.application.task.PutTaskCommand;
import com.sladamos.organizer.application.task.TaskView;
import com.sladamos.organizer.domain.task.TaskId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/tasks", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer tasks")
public class OrganizerTaskController {

    private final OrganizerTaskService organizerTaskService;
    private final OrganizerTaskRequestMapper organizerTaskRequestMapper;

    public OrganizerTaskController(
            OrganizerTaskService organizerTaskService, OrganizerTaskRequestMapper organizerTaskRequestMapper) {
        this.organizerTaskService = organizerTaskService;
        this.organizerTaskRequestMapper = organizerTaskRequestMapper;
    }

    @GetMapping
    public List<TaskView> organizerTasks() {
        return organizerTaskService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Task added at the end of the list")
    @ApiResponse(responseCode = "200", description = "Title, description and timing replaced")
    public ResponseEntity<TaskView> putOrganizerTask(@PathVariable UUID id, @RequestBody PutTaskRequest request) {
        TaskId taskId = new TaskId(id);
        PutTaskCommand command = organizerTaskRequestMapper.putTaskCommand(taskId, request);
        PutOutcome outcome = organizerTaskService.put(command);
        TaskView view = organizerTaskService.task(taskId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PutMapping("/{id}/due")
    @ApiResponse(responseCode = "200", description = "The task was moved; ONCE keeps a fixed schedule, SCHEDULE moves it")
    public TaskView putOrganizerTaskDue(@PathVariable UUID id, @RequestBody PutTaskDueRequest request) {
        TaskId taskId = new TaskId(id);
        MoveTaskCommand command = organizerTaskRequestMapper.moveTaskCommand(taskId, request);
        organizerTaskService.move(command);
        return organizerTaskService.task(taskId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The task and its history do not exist any more")
    public void deleteOrganizerTask(@PathVariable UUID id) {
        TaskId taskId = new TaskId(id);
        organizerTaskService.remove(taskId);
    }
}
