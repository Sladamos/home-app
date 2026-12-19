package com.sladamos.organizer.api;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.equipment.AddEquipmentPhotoCommand;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentPhotoService;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizer/equipment/{equipmentId}/photos/{photoId}")
@Tag(name = "Organizer equipment photos")
public class OrganizerEquipmentPhotoController {

    private static final CacheControl KEEP_FOR_A_YEAR =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();

    private final OrganizerEquipmentPhotoService organizerEquipmentPhotoService;

    public OrganizerEquipmentPhotoController(OrganizerEquipmentPhotoService organizerEquipmentPhotoService) {
        this.organizerEquipmentPhotoService = organizerEquipmentPhotoService;
    }

    @GetMapping(produces = MediaType.IMAGE_JPEG_VALUE)
    @ApiResponse(responseCode = "200", description = "The photo; another photo has another id")
    public ResponseEntity<byte[]> organizerEquipmentPhoto(@PathVariable UUID equipmentId, @PathVariable UUID photoId) {
        byte[] content =
                organizerEquipmentPhotoService.photo(new EquipmentId(equipmentId), new EquipmentPhotoId(photoId));
        return ResponseEntity.ok()
                .cacheControl(KEEP_FOR_A_YEAR)
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.IMAGE_JPEG)
                .body(content);
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ApiResponse(responseCode = "201", description = "The JPEG photo is stored in place of the previous one")
    @ApiResponse(responseCode = "200", description = "This photo was stored before; nothing changed")
    public ResponseEntity<Void> putOrganizerEquipmentPhoto(
            @PathVariable UUID equipmentId, @PathVariable UUID photoId, @RequestBody byte[] content) {
        AddEquipmentPhotoCommand command = new AddEquipmentPhotoCommand(
                new EquipmentId(equipmentId), new EquipmentPhotoId(photoId), new PhotoContent(content));
        PutOutcome outcome = organizerEquipmentPhotoService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The equipment does not have this photo any more")
    public void removeOrganizerEquipmentPhoto(@PathVariable UUID equipmentId, @PathVariable UUID photoId) {
        organizerEquipmentPhotoService.remove(new EquipmentId(equipmentId), new EquipmentPhotoId(photoId));
    }
}
