package com.sladamos.organizer.api;

import com.sladamos.organizer.application.equipment.EquipmentEntryKey;
import com.sladamos.organizer.api.request.PutEquipmentEntryRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentEntryService;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizer/equipment/{equipmentId}/entries/{entryId}")
@Tag(name = "Organizer equipment entries")
public class OrganizerEquipmentEntryController {

    private final OrganizerEquipmentEntryService organizerEquipmentEntryService;
    private final OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper;

    public OrganizerEquipmentEntryController(
            OrganizerEquipmentEntryService organizerEquipmentEntryService,
            OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper) {
        this.organizerEquipmentEntryService = organizerEquipmentEntryService;
        this.organizerEquipmentRequestMapper = organizerEquipmentRequestMapper;
    }

    @PutMapping
    @ApiResponse(responseCode = "201", description = "Entry added")
    @ApiResponse(responseCode = "200", description = "Entry replaced")
    public ResponseEntity<Void> putOrganizerEquipmentEntry(
            @PathVariable UUID equipmentId, @PathVariable UUID entryId, @RequestBody PutEquipmentEntryRequest request) {
        EquipmentEntryKey key = new EquipmentEntryKey(new EquipmentId(equipmentId), new EquipmentEntryId(entryId));
        EquipmentEntry entry = organizerEquipmentRequestMapper.entry(key, request);
        PutOutcome outcome = organizerEquipmentEntryService.put(entry);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The entry does not exist any more")
    public void removeOrganizerEquipmentEntry(@PathVariable UUID equipmentId, @PathVariable UUID entryId) {
        organizerEquipmentEntryService.remove(new EquipmentId(equipmentId), new EquipmentEntryId(entryId));
    }
}
