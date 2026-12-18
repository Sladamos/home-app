package com.sladamos.organizer.api;

import com.sladamos.organizer.application.task.OrganizerTrashService;
import com.sladamos.organizer.application.task.TrashedTaskView;
import com.sladamos.organizer.domain.task.TaskId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer trash")
public class OrganizerTrashController {

    private final OrganizerTrashService organizerTrashService;

    public OrganizerTrashController(OrganizerTrashService organizerTrashService) {
        this.organizerTrashService = organizerTrashService;
    }

    @GetMapping
    public List<TrashedTaskView> organizerTrash() {
        return organizerTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The task waits in the trash for 30 days")
    public void putOrganizerTaskInTrash(@PathVariable UUID id) {
        TaskId taskId = new TaskId(id);
        organizerTrashService.moveToTrash(taskId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The task is back with its whole history")
    public void restoreOrganizerTaskFromTrash(@PathVariable UUID id) {
        TaskId taskId = new TaskId(id);
        organizerTrashService.restore(taskId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Tasks from the trash and their history do not exist any more")
    public void emptyOrganizerTrash() {
        organizerTrashService.empty();
    }
}
