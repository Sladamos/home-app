package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.UploadedFile;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentManualService;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.ManualFile;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizer/equipment/{equipmentId}/manual")
@Tag(name = "Organizer equipment manual")
public class OrganizerEquipmentManualController {

    private final OrganizerEquipmentManualService organizerEquipmentManualService;
    private final OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper;

    public OrganizerEquipmentManualController(
            OrganizerEquipmentManualService organizerEquipmentManualService,
            OrganizerEquipmentRequestMapper organizerEquipmentRequestMapper) {
        this.organizerEquipmentManualService = organizerEquipmentManualService;
        this.organizerEquipmentRequestMapper = organizerEquipmentRequestMapper;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "The PDF kept on this computer")
    @ApiResponse(responseCode = "404", description = "This computer does not have the file")
    public ResponseEntity<byte[]> organizerEquipmentManual(@PathVariable UUID equipmentId) {
        ManualFile manual = organizerEquipmentManualService.manual(new EquipmentId(equipmentId));
        ContentDisposition inline = ContentDisposition.inline()
                .filename(manual.name().value(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, inline.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_PDF)
                .body(manual.content().bytes());
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The PDF is kept on this computer only")
    public void putOrganizerEquipmentManual(
            @PathVariable UUID equipmentId, @RequestParam String name, @RequestBody byte[] content) {
        ManualFile file = organizerEquipmentRequestMapper.manualFile(new UploadedFile(name, content));
        organizerEquipmentManualService.put(new EquipmentId(equipmentId), file);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "This computer does not have the file any more; the link stays")
    public void removeOrganizerEquipmentManual(@PathVariable UUID equipmentId) {
        organizerEquipmentManualService.remove(new EquipmentId(equipmentId));
    }
}
