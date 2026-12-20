package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.UploadedFile;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.warranty.AddProofCommand;
import com.sladamos.organizer.application.warranty.OrganizerProofService;
import com.sladamos.organizer.application.warranty.ProofFile;
import com.sladamos.organizer.application.warranty.ProofKey;
import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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
@RequestMapping(path = "/api/organizer/warranties/{warrantyId}/proofs/{proofId}")
@Tag(name = "Organizer warranty proofs")
public class OrganizerWarrantyProofController {

    private static final CacheControl KEEP_FOR_A_YEAR =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();

    private final OrganizerProofService organizerProofService;
    private final OrganizerWarrantyRequestMapper organizerWarrantyRequestMapper;

    public OrganizerWarrantyProofController(
            OrganizerProofService organizerProofService,
            OrganizerWarrantyRequestMapper organizerWarrantyRequestMapper) {
        this.organizerProofService = organizerProofService;
        this.organizerWarrantyRequestMapper = organizerWarrantyRequestMapper;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "The photo or the PDF; a proof never changes")
    public ResponseEntity<byte[]> organizerWarrantyProof(@PathVariable UUID warrantyId, @PathVariable UUID proofId) {
        ProofFile file = organizerProofService.file(new WarrantyId(warrantyId), new ProofId(proofId));
        MediaType contentType =
                switch (file.proof().kind()) {
                    case JPEG -> MediaType.IMAGE_JPEG;
                    case PDF -> MediaType.APPLICATION_PDF;
                };
        ContentDisposition inline = ContentDisposition.inline()
                .filename(file.proof().name().value(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(KEEP_FOR_A_YEAR)
                .header(HttpHeaders.CONTENT_DISPOSITION, inline.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(contentType)
                .body(file.content());
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ApiResponse(responseCode = "201", description = "The JPEG or PDF file is stored with the warranty")
    @ApiResponse(responseCode = "200", description = "This proof was stored before; nothing changed")
    public ResponseEntity<Void> putOrganizerWarrantyProof(
            @PathVariable UUID warrantyId,
            @PathVariable UUID proofId,
            @RequestParam String name,
            @RequestBody byte[] content) {
        ProofKey key = new ProofKey(new WarrantyId(warrantyId), new ProofId(proofId));
        UploadedFile file = new UploadedFile(name, content);
        AddProofCommand command = organizerWarrantyRequestMapper.addProofCommand(key, file);
        PutOutcome outcome = organizerProofService.add(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The file does not exist any more")
    public void removeOrganizerWarrantyProof(@PathVariable UUID warrantyId, @PathVariable UUID proofId) {
        organizerProofService.remove(new WarrantyId(warrantyId), new ProofId(proofId));
    }
}
