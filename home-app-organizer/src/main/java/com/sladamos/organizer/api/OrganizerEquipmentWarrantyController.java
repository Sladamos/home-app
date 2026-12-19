package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutEquipmentWarrantiesRequest;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentWarrantyService;
import com.sladamos.organizer.application.equipment.PinWarrantiesCommand;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/equipment/{equipmentId}/warranties", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer equipment warranties")
public class OrganizerEquipmentWarrantyController {

    private final OrganizerEquipmentWarrantyService organizerEquipmentWarrantyService;
    private final OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper;

    public OrganizerEquipmentWarrantyController(
            OrganizerEquipmentWarrantyService organizerEquipmentWarrantyService,
            OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper) {
        this.organizerEquipmentWarrantyService = organizerEquipmentWarrantyService;
        this.organizerEquipmentRequestMapper = organizerEquipmentRequestMapper;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Exactly these warranties belong to the equipment")
    public void putOrganizerEquipmentWarranties(
            @PathVariable UUID equipmentId, @RequestBody PutEquipmentWarrantiesRequest request) {
        PinWarrantiesCommand command =
                organizerEquipmentRequestMapper.pinWarrantiesCommand(new EquipmentId(equipmentId), request);
        organizerEquipmentWarrantyService.pin(command);
    }
}
