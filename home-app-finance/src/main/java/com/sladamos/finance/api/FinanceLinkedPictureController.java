package com.sladamos.finance.api;

import com.sladamos.finance.application.picture.FinanceLinkedPictureService;
import com.sladamos.finance.domain.picture.LinkedPicture;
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
@RequestMapping(path = "/api/finance/linked-pictures")
@Tag(name = "Finance linked pictures")
public class FinanceLinkedPictureController {

    private final FinanceLinkedPictureService financeLinkedPictureService;

    public FinanceLinkedPictureController(FinanceLinkedPictureService financeLinkedPictureService) {
        this.financeLinkedPictureService = financeLinkedPictureService;
    }

    @GetMapping(produces = MediaType.IMAGE_PNG_VALUE)
    @ApiResponse(responseCode = "200", description = "The picture at a web address the user pasted as an icon")
    @ApiResponse(
            responseCode = "404",
            description = "The address is not a public web address of a picture or the picture could not be fetched")
    public ResponseEntity<byte[]> financeLinkedPicture(@RequestParam String link) {
        Optional<LinkedPicture> picture = financeLinkedPictureService.pictureAt(link);
        return picture.map(found -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(found.contentType()))
                        .body(found.image()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
