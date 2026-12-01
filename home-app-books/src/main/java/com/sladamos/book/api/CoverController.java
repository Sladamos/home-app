package com.sladamos.book.api;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

@RestController
@Tag(name = "Covers")
@RequestMapping("/api/covers/{id}")
public class CoverController {

    private static final Duration ONE_YEAR = Duration.ofDays(365);

    private final CoverStorage coverStorage;

    public CoverController(CoverStorage coverStorage) {
        this.coverStorage = coverStorage;
    }

    @GetMapping(path = "/thumbnail", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> coverThumbnail(@PathVariable UUID id, WebRequest request) {
        return cover(id, CoverVariant.THUMBNAIL, request);
    }

    @GetMapping(path = "/full", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> fullCover(@PathVariable UUID id, WebRequest request) {
        return cover(id, CoverVariant.FULL, request);
    }

    private ResponseEntity<byte[]> cover(UUID id, CoverVariant variant, WebRequest request) {
        String variantName = variant.name().toLowerCase(Locale.ROOT);
        String etag = "\"" + id + "-" + variantName + "\"";
        if (request.checkNotModified(etag)) {
            return null;
        }
        CoverId coverId = new CoverId(id);
        CacheControl cacheControl = CacheControl.maxAge(ONE_YEAR).cachePrivate().immutable();
        return coverStorage
                .load(coverId, variant)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.IMAGE_JPEG)
                        .cacheControl(cacheControl)
                        .eTag(etag)
                        .body(image))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
