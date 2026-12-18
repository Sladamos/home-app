package com.sladamos.organizer.api;

import com.sladamos.organizer.application.warranty.OrganizerWarrantyTrashService;
import com.sladamos.organizer.application.warranty.TrashedWarrantyView;
import com.sladamos.organizer.domain.warranty.WarrantyId;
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
@RequestMapping(path = "/api/organizer/warranty-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer warranty trash")
public class OrganizerWarrantyTrashController {

    private final OrganizerWarrantyTrashService organizerWarrantyTrashService;

    public OrganizerWarrantyTrashController(OrganizerWarrantyTrashService organizerWarrantyTrashService) {
        this.organizerWarrantyTrashService = organizerWarrantyTrashService;
    }

    @GetMapping
    public List<TrashedWarrantyView> organizerWarrantyTrash() {
        return organizerWarrantyTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The warranty waits in the trash for 30 days")
    public void putOrganizerWarrantyInTrash(@PathVariable UUID id) {
        WarrantyId warrantyId = new WarrantyId(id);
        organizerWarrantyTrashService.moveToTrash(warrantyId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The warranty is back with its proofs of purchase")
    public void restoreOrganizerWarrantyFromTrash(@PathVariable UUID id) {
        WarrantyId warrantyId = new WarrantyId(id);
        organizerWarrantyTrashService.restore(warrantyId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Warranties from the trash and their files do not exist any more")
    public void emptyOrganizerWarrantyTrash() {
        organizerWarrantyTrashService.empty();
    }
}
