package com.sladamos.book.api;

import com.sladamos.book.application.scanner.ScanSessionService;
import com.sladamos.book.application.scanner.ScannerStatus;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/scanner", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book scanner")
public class BookScannerController {

    private final ScanSessionService scanSessionService;

    public BookScannerController(ScanSessionService scanSessionService) {
        this.scanSessionService = scanSessionService;
    }

    @GetMapping
    public ScannerStatus bookScanner() {
        return scanSessionService.status();
    }
}
