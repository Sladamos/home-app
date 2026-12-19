package com.sladamos.organizer.api;

import com.sladamos.organizer.application.equipment.OrganizerEquipmentManualService;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        path = "/api/organizer/equipment/{equipmentId}/manual-download",
        produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer equipment manual download")
public class OrganizerEquipmentManualDownloadController {

    private final OrganizerEquipmentManualService organizerEquipmentManualService;

    public OrganizerEquipmentManualDownloadController(OrganizerEquipmentManualService organizerEquipmentManualService) {
        this.organizerEquipmentManualService = organizerEquipmentManualService;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The PDF from the link is on this computer")
    @ApiResponse(responseCode = "422", description = "The link does not lead to a PDF or does not answer")
    public void downloadOrganizerEquipmentManual(@PathVariable UUID equipmentId) {
        organizerEquipmentManualService.download(new EquipmentId(equipmentId));
    }
}
