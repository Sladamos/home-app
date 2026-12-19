package com.sladamos.organizer.api;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.page.AddNotePictureCommand;
import com.sladamos.organizer.application.page.OrganizerNotePictureService;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.page.NotePictureId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.CacheControl;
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
@RequestMapping("/api/organizer/note-pictures/{id}")
@Tag(name = "Organizer note pictures")
public class OrganizerNotePictureController {

    private static final CacheControl KEEP_FOR_A_YEAR =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();

    private final OrganizerNotePictureService organizerNotePictureService;

    public OrganizerNotePictureController(OrganizerNotePictureService organizerNotePictureService) {
        this.organizerNotePictureService = organizerNotePictureService;
    }

    @GetMapping(produces = MediaType.IMAGE_JPEG_VALUE)
    @ApiResponse(responseCode = "200", description = "The picture; another picture has another id")
    public ResponseEntity<byte[]> organizerNotePicture(@PathVariable UUID id) {
        byte[] content = organizerNotePictureService.picture(new NotePictureId(id));
        return ResponseEntity.ok()
                .cacheControl(KEEP_FOR_A_YEAR)
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.IMAGE_JPEG)
                .body(content);
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ApiResponse(responseCode = "201", description = "The JPEG picture waits to be used in a page")
    @ApiResponse(responseCode = "200", description = "This picture was stored before; nothing changed")
    public ResponseEntity<Void> putOrganizerNotePicture(@PathVariable UUID id, @RequestBody byte[] content) {
        AddNotePictureCommand command = new AddNotePictureCommand(new NotePictureId(id), new PhotoContent(content));
        PutOutcome outcome = organizerNotePictureService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }
}
