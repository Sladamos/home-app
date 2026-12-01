package com.sladamos.book.api;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Book covers")
@RequestMapping(path = "/api/books/covers/{coverId}", produces = MediaType.IMAGE_JPEG_VALUE)
public class BookCoverController {

    private static final CacheControl KEEP_FOR_A_YEAR =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();

    private final CoverStorage coverStorage;

    public BookCoverController(CoverStorage coverStorage) {
        this.coverStorage = coverStorage;
    }

    @GetMapping("/thumbnail")
    public ResponseEntity<byte[]> bookCoverThumbnail(@PathVariable UUID coverId) {
        return cover(coverId, CoverVariant.THUMBNAIL);
    }

    @GetMapping("/full")
    public ResponseEntity<byte[]> fullBookCover(@PathVariable UUID coverId) {
        return cover(coverId, CoverVariant.FULL);
    }

    private ResponseEntity<byte[]> cover(UUID id, CoverVariant variant) {
        CoverId coverId = new CoverId(id);
        return coverStorage
                .load(coverId, variant)
                .map(image -> ResponseEntity.ok().cacheControl(KEEP_FOR_A_YEAR).body(image))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
