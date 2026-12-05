package com.sladamos.book.api;

import com.sladamos.book.application.scanner.ScanSessionService;
import com.sladamos.book.application.scanner.ScanSessionView;
import com.sladamos.book.application.scanner.StartedScanSession;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Base64;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/scanner/sessions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book scanner")
public class BookScanSessionController {

    private static final String PNG_DATA_PREFIX = "data:image/png;base64,";

    private final ScanSessionService scanSessionService;

    private final ScanSessionRequestMapper scanSessionRequestMapper;

    public BookScanSessionController(
            ScanSessionService scanSessionService, ScanSessionRequestMapper scanSessionRequestMapper) {
        this.scanSessionService = scanSessionService;
        this.scanSessionRequestMapper = scanSessionRequestMapper;
    }

    @PutMapping("/{sessionId}")
    public StartedScanSessionResponse startScanSession(@PathVariable UUID sessionId) {
        StartedScanSession startedScanSession =
                scanSessionService.start(scanSessionRequestMapper.startCommand(sessionId));
        String pairingCode = PNG_DATA_PREFIX + Base64.getEncoder().encodeToString(startedScanSession.pairingCodePng());
        return new StartedScanSessionResponse(pairingCode, startedScanSession.expiresAt());
    }

    @GetMapping("/{sessionId}")
    public ScanSessionView scanSession(@PathVariable UUID sessionId) {
        return scanSessionService.session(sessionId);
    }

    @DeleteMapping("/{sessionId}/books/{isbn}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgetScannedBook(@PathVariable UUID sessionId, @PathVariable String isbn) {
        scanSessionService.forgetIsbn(scanSessionRequestMapper.forgetCommand(sessionId, isbn));
    }

    @DeleteMapping("/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void endScanSession(@PathVariable UUID sessionId) {
        scanSessionService.end(scanSessionRequestMapper.endCommand(sessionId));
    }
}
