package com.sladamos.book.api;

import com.sladamos.book.application.lookup.BookLookup;
import com.sladamos.book.application.lookup.BookLookupService;
import com.sladamos.book.application.lookup.FoundCover;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/isbn-lookups")
@Tag(name = "Book data from the internet")
public class IsbnLookupController {

    private static final Duration COVER_CACHE = Duration.ofHours(1);

    private final BookLookupService bookLookupService;

    public IsbnLookupController(BookLookupService bookLookupService) {
        this.bookLookupService = bookLookupService;
    }

    @GetMapping(path = "/{isbn}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(
            responseCode = "200",
            description = "What the National Library, e-ISBN, Wikidata and Open Library know about the edition;"
                    + " a source that does not answer is reported as FAILED")
    @ApiResponse(responseCode = "400", description = "The ISBN is not valid")
    public BookLookup lookUp(@PathVariable String isbn) {
        Isbn edition = new Isbn(isbn);
        return bookLookupService.lookUp(edition);
    }

    @GetMapping(path = "/{isbn}/cover", produces = MediaType.IMAGE_JPEG_VALUE)
    @ApiResponse(responseCode = "200", description = "Cover of the edition found on the internet")
    @ApiResponse(responseCode = "404", description = "No cover of the edition was found")
    public ResponseEntity<byte[]> cover(@PathVariable String isbn) {
        Isbn edition = new Isbn(isbn);
        Optional<FoundCover> cover = bookLookupService.coverOf(edition);
        return cover.map(found -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(found.contentType()))
                        .cacheControl(CacheControl.maxAge(COVER_CACHE))
                        .body(found.image()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
