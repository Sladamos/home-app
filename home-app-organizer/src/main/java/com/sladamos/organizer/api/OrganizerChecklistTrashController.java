package com.sladamos.organizer.api;

import com.sladamos.organizer.application.checklist.OrganizerChecklistTrashService;
import com.sladamos.organizer.application.checklist.TrashedChecklistView;
import com.sladamos.organizer.domain.checklist.ChecklistId;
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
@RequestMapping(path = "/api/organizer/checklist-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer checklist trash")
public class OrganizerChecklistTrashController {

    private final OrganizerChecklistTrashService organizerChecklistTrashService;

    public OrganizerChecklistTrashController(OrganizerChecklistTrashService organizerChecklistTrashService) {
        this.organizerChecklistTrashService = organizerChecklistTrashService;
    }

    @GetMapping
    public List<TrashedChecklistView> organizerChecklistTrash() {
        return organizerChecklistTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The list waits in the trash for 30 days")
    public void putOrganizerChecklistInTrash(@PathVariable UUID id) {
        ChecklistId checklistId = new ChecklistId(id);
        organizerChecklistTrashService.moveToTrash(checklistId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The list is back where it was")
    public void restoreOrganizerChecklistFromTrash(@PathVariable UUID id) {
        ChecklistId checklistId = new ChecklistId(id);
        organizerChecklistTrashService.restore(checklistId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Lists from the trash do not exist any more")
    public void emptyOrganizerChecklistTrash() {
        organizerChecklistTrashService.empty();
    }
}
