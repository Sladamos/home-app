package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutEquipmentRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.equipment.EquipmentView;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentService;
import com.sladamos.organizer.application.equipment.PutEquipmentCommand;
import com.sladamos.organizer.domain.equipment.EquipmentId;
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
@RequestMapping(path = "/api/organizer/equipment", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer equipment")
public class OrganizerEquipmentController {

    private final OrganizerEquipmentService organizerEquipmentService;
    private final OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper;

    public OrganizerEquipmentController(
            OrganizerEquipmentService organizerEquipmentService,
            OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper) {
        this.organizerEquipmentService = organizerEquipmentService;
        this.organizerEquipmentRequestMapper = organizerEquipmentRequestMapper;
    }

    @GetMapping
    public List<EquipmentView> organizerEquipment() {
        return organizerEquipmentService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Equipment added")
    @ApiResponse(responseCode = "200", description = "Everything but the photo, the manual and the entries replaced")
    public ResponseEntity<EquipmentView> putOrganizerEquipment(
            @PathVariable UUID id, @RequestBody PutEquipmentRequest request) {
        EquipmentId equipmentId = new EquipmentId(id);
        PutEquipmentCommand command = organizerEquipmentRequestMapper.putEquipmentCommand(equipmentId, request);
        PutOutcome outcome = organizerEquipmentService.put(command);
        EquipmentView view = organizerEquipmentService.equipment(equipmentId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }
}
