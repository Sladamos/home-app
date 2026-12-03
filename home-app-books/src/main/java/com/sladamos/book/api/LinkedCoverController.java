package com.sladamos.book.api;

import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.application.lookup.LinkedCoverService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Optional;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/linked-covers")
@Tag(name = "Book data from the internet")
public class LinkedCoverController {

    private final LinkedCoverService linkedCoverService;

    public LinkedCoverController(LinkedCoverService linkedCoverService) {
        this.linkedCoverService = linkedCoverService;
    }

    @GetMapping(produces = MediaType.IMAGE_JPEG_VALUE)
    @ApiResponse(responseCode = "200", description = "The picture at a web address the user pasted as a cover")
    @ApiResponse(
            responseCode = "404",
            description = "The address is not a public web address of a picture or the picture could not be fetched")
    public ResponseEntity<byte[]> cover(@RequestParam String link) {
        Optional<FoundCover> cover = linkedCoverService.coverAt(link);
        return cover.map(found -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(found.contentType()))
                        .body(found.image()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
