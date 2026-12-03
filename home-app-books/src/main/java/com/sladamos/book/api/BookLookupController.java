package com.sladamos.book.api;

import com.sladamos.book.application.lookup.BookLookup;
import com.sladamos.book.application.lookup.BookLookupService;
import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.application.lookup.LinkedCoverService;
import com.sladamos.book.domain.details.Isbn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.Optional;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books")
@Tag(name = "Book data from the internet")
public class BookLookupController {

    private static final Duration COVER_CACHE = Duration.ofHours(1);

    private final BookLookupService bookLookupService;

    private final LinkedCoverService linkedCoverService;

    public BookLookupController(BookLookupService bookLookupService, LinkedCoverService linkedCoverService) {
        this.bookLookupService = bookLookupService;
        this.linkedCoverService = linkedCoverService;
    }

    @GetMapping(path = "/isbn-lookups/{isbn}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(
            responseCode = "200",
            description = "What e-ISBN, the National Library, the Library of Congress, Wikidata and Open Library"
                    + " know about the edition; a source that does not answer is reported as FAILED")
    @ApiResponse(responseCode = "400", description = "The ISBN is not valid")
    public BookLookup lookUp(@PathVariable String isbn) {
        Isbn edition = new Isbn(isbn);
        return bookLookupService.lookUp(edition);
    }

    @GetMapping(path = "/isbn-lookups/{isbn}/covers/{cover}", produces = MediaType.IMAGE_JPEG_VALUE)
    @ApiResponse(
            responseCode = "200",
            description = "One of the covers offered in the lookup: of the edition or of another edition")
    @ApiResponse(responseCode = "404", description = "There is no such cover")
    public ResponseEntity<byte[]> lookupCover(@PathVariable String isbn, @PathVariable String cover) {
        Isbn edition = new Isbn(isbn);
        Optional<FoundCover> found = bookLookupService.coverOf(edition, cover);
        return found.map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(image.contentType()))
                        .cacheControl(CacheControl.maxAge(COVER_CACHE))
                        .body(image.image()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping(path = "/linked-covers", produces = MediaType.IMAGE_JPEG_VALUE)
    @ApiResponse(responseCode = "200", description = "The picture at a web address the user pasted as a cover")
    @ApiResponse(
            responseCode = "404",
            description = "The address is not a public web address of a picture or the picture could not be fetched")
    public ResponseEntity<byte[]> linkedCover(@RequestParam String link) {
        Optional<FoundCover> cover = linkedCoverService.coverAt(link);
        return cover.map(found -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(found.contentType()))
                        .body(found.image()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
