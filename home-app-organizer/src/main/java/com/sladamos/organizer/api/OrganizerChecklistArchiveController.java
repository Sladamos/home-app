package com.sladamos.organizer.api;

import com.sladamos.organizer.application.checklist.OrganizerChecklistService;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/checklist-archive", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer checklist archive")
public class OrganizerChecklistArchiveController {

    private final OrganizerChecklistService organizerChecklistService;

    public OrganizerChecklistArchiveController(OrganizerChecklistService organizerChecklistService) {
        this.organizerChecklistService = organizerChecklistService;
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The list is in the archive")
    public void putOrganizerChecklistInArchive(@PathVariable UUID id) {
        ChecklistId checklistId = new ChecklistId(id);
        organizerChecklistService.archive(checklistId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The list is open again")
    public void restoreOrganizerChecklistFromArchive(@PathVariable UUID id) {
        ChecklistId checklistId = new ChecklistId(id);
        organizerChecklistService.unarchive(checklistId);
    }
}
