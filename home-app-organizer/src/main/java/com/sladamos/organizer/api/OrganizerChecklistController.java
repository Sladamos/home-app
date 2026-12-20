package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PatchChecklistRequest;
import com.sladamos.organizer.api.request.PutChecklistRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.checklist.ChangeChecklistCommand;
import com.sladamos.organizer.application.checklist.ChecklistView;
import com.sladamos.organizer.application.checklist.OrganizerChecklistService;
import com.sladamos.organizer.application.checklist.PutChecklistCommand;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/checklists", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer checklists")
public class OrganizerChecklistController {

    private final OrganizerChecklistService organizerChecklistService;
    private final OrganizerChecklistRequestMapper organizerChecklistRequestMapper;

    public OrganizerChecklistController(
            OrganizerChecklistService organizerChecklistService,
            OrganizerChecklistRequestMapper organizerChecklistRequestMapper) {
        this.organizerChecklistService = organizerChecklistService;
        this.organizerChecklistRequestMapper = organizerChecklistRequestMapper;
    }

    @GetMapping
    public List<ChecklistView> organizerChecklists() {
        return organizerChecklistService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "List added, with the items of the copied one")
    @ApiResponse(responseCode = "200", description = "Name and kind replaced, items stay")
    public ResponseEntity<ChecklistView> putOrganizerChecklist(
            @PathVariable UUID id, @RequestBody PutChecklistRequest request) {
        ChecklistId checklistId = new ChecklistId(id);
        PutChecklistCommand command = organizerChecklistRequestMapper.putChecklistCommand(checklistId, request);
        PutOutcome outcome = organizerChecklistService.put(command);
        ChecklistView view = organizerChecklistService.checklist(checklistId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Named items added, changed or removed")
    public ChecklistView patchOrganizerChecklist(@PathVariable UUID id, @RequestBody PatchChecklistRequest request) {
        ChecklistId checklistId = new ChecklistId(id);
        ChangeChecklistCommand command = organizerChecklistRequestMapper.changeChecklistCommand(checklistId, request);
        organizerChecklistService.change(command);
        return organizerChecklistService.checklist(checklistId);
    }
}
