package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutWarrantyRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.warranty.OrganizerWarrantyService;
import com.sladamos.organizer.application.warranty.PutWarrantyCommand;
import com.sladamos.organizer.application.warranty.WarrantyView;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/warranties", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer warranties")
public class OrganizerWarrantyController {

    private final OrganizerWarrantyService organizerWarrantyService;
    private final OrganizerWarrantyRequestMapper organizerWarrantyRequestMapper;

    public OrganizerWarrantyController(
            OrganizerWarrantyService organizerWarrantyService,
            OrganizerWarrantyRequestMapper organizerWarrantyRequestMapper) {
        this.organizerWarrantyService = organizerWarrantyService;
        this.organizerWarrantyRequestMapper = organizerWarrantyRequestMapper;
    }

    @GetMapping
    public List<WarrantyView> organizerWarranties() {
        return organizerWarrantyService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Warranty added")
    @ApiResponse(responseCode = "200", description = "Everything but the proofs of purchase replaced")
    public ResponseEntity<WarrantyView> putOrganizerWarranty(
            @PathVariable UUID id, @RequestBody PutWarrantyRequest request) {
        WarrantyId warrantyId = new WarrantyId(id);
        PutWarrantyCommand command = organizerWarrantyRequestMapper.putWarrantyCommand(warrantyId, request);
        PutOutcome outcome = organizerWarrantyService.put(command);
        WarrantyView view = organizerWarrantyService.warranty(warrantyId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }
}
