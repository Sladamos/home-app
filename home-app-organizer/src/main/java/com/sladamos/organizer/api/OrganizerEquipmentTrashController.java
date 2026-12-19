package com.sladamos.organizer.api;

import com.sladamos.organizer.application.equipment.OrganizerEquipmentTrashService;
import com.sladamos.organizer.application.equipment.TrashedEquipmentView;
import com.sladamos.organizer.domain.equipment.EquipmentId;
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
@RequestMapping(path = "/api/organizer/equipment-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer equipment trash")
public class OrganizerEquipmentTrashController {

    private final OrganizerEquipmentTrashService organizerEquipmentTrashService;

    public OrganizerEquipmentTrashController(OrganizerEquipmentTrashService organizerEquipmentTrashService) {
        this.organizerEquipmentTrashService = organizerEquipmentTrashService;
    }

    @GetMapping
    public List<TrashedEquipmentView> organizerEquipmentTrash() {
        return organizerEquipmentTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The equipment waits in the trash for 30 days")
    public void putOrganizerEquipmentInTrash(@PathVariable UUID id) {
        EquipmentId equipmentId = new EquipmentId(id);
        organizerEquipmentTrashService.moveToTrash(equipmentId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The equipment is back with everything it had")
    public void restoreOrganizerEquipmentFromTrash(@PathVariable UUID id) {
        EquipmentId equipmentId = new EquipmentId(id);
        organizerEquipmentTrashService.restore(equipmentId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Equipment from the trash and its files do not exist any more; its warranties stay")
    public void emptyOrganizerEquipmentTrash() {
        organizerEquipmentTrashService.empty();
    }
}
