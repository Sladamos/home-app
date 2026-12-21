package com.sladamos.flat.api;

import com.sladamos.flat.application.photo.AddFlatPhotoCommand;
import com.sladamos.flat.application.photo.FlatPhotoService;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.photo.FlatPhoto;
import com.sladamos.flat.domain.photo.FlatPhotoContent;
import com.sladamos.flat.domain.photo.FlatPhotoId;
import com.sladamos.flat.domain.photo.FlatPhotoPurpose;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flat")
@Tag(name = "Flat photos")
public class FlatPhotoController {

    private static final Duration YEAR = Duration.ofDays(365);

    private final FlatPhotoService flatPhotoService;

    public FlatPhotoController(FlatPhotoService flatPhotoService) {
        this.flatPhotoService = flatPhotoService;
    }

    @GetMapping("/photos/{photoId}")
    public ResponseEntity<byte[]> flatPhoto(@PathVariable UUID photoId) {
        FlatPhotoContent content = flatPhotoService.content(new FlatPhotoId(photoId));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(YEAR).cachePrivate().immutable())
                .contentType(MediaType.parseMediaType(content.kind().mediaType()))
                .body(content.bytes());
    }

    @PutMapping(path = "/flats/{id}/photos/{photoId}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addFlatPhoto(
            @PathVariable UUID id,
            @PathVariable UUID photoId,
            @RequestParam(defaultValue = "GALLERY") FlatPhotoPurpose purpose,
            @RequestBody byte[] file) {
        FlatPhoto photo = new FlatPhoto(new FlatPhotoId(photoId), new FlatId(id), purpose);
        FlatPhotoContent content = new FlatPhotoContent(file);
        flatPhotoService.add(new AddFlatPhotoCommand(photo, content));
    }

    @DeleteMapping("/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFlatPhoto(@PathVariable UUID photoId) {
        flatPhotoService.remove(new FlatPhotoId(photoId));
    }
}
