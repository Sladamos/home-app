package com.sladamos.book.api;

import com.sladamos.book.api.request.StartScanSessionRequest;
import com.sladamos.book.application.scanner.ScanSessionService;
import com.sladamos.book.application.scanner.ScanSessionView;
import com.sladamos.book.application.scanner.ScannerStatus;
import com.sladamos.book.application.scanner.ScannerStatusService;
import com.sladamos.book.application.scanner.StartScanSessionCommand;
import com.sladamos.book.application.scanner.StartedScanSession;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Base64;
import java.util.Optional;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/scanner", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book scanner")
public class BookScannerController {

    private static final String PNG_DATA_PREFIX = "data:image/png;base64,";

    private final ScanSessionService scanSessionService;

    private final ScannerStatusService scannerStatusService;

    private final ScannerRequestMapper scannerRequestMapper;

    public BookScannerController(
            ScanSessionService scanSessionService,
            ScannerStatusService scannerStatusService,
            ScannerRequestMapper scannerRequestMapper) {
        this.scanSessionService = scanSessionService;
        this.scannerStatusService = scannerStatusService;
        this.scannerRequestMapper = scannerRequestMapper;
    }

    @GetMapping
    public ScannerStatus bookScanner() {
        return scannerStatusService.status();
    }

    @PutMapping("/sessions/{sessionId}")
    public StartedScanSessionResponse startScanSession(
            @PathVariable UUID sessionId, @RequestBody(required = false) StartScanSessionRequest request) {
        StartScanSessionCommand command = scannerRequestMapper.startScanSessionCommand(sessionId, request);
        StartedScanSession startedScanSession = scanSessionService.start(command);
        String pairingCode = PNG_DATA_PREFIX + Base64.getEncoder().encodeToString(startedScanSession.pairingCodePng());
        return new StartedScanSessionResponse(pairingCode, startedScanSession.expiresAt());
    }

    @GetMapping("/sessions/{sessionId}")
    public ScanSessionView scanSession(@PathVariable UUID sessionId) {
        return scanSessionService.session(sessionId);
    }

    @GetMapping(path = "/sessions/{sessionId}/covers/{isbn}", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> scannedCover(@PathVariable UUID sessionId, @PathVariable String isbn) {
        Optional<byte[]> cover = scanSessionService.cover(sessionId, isbn);
        return photoOrNotFound(cover);
    }

    @GetMapping(path = "/sessions/{sessionId}/book-cover", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> scannedBookCover(@PathVariable UUID sessionId) {
        Optional<byte[]> cover = scanSessionService.bookCover(sessionId);
        return photoOrNotFound(cover);
    }

    @DeleteMapping("/sessions/{sessionId}/books/{isbn}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgetScannedBook(@PathVariable UUID sessionId, @PathVariable String isbn) {
        scanSessionService.forgetIsbn(sessionId, isbn);
    }

    @DeleteMapping("/sessions/{sessionId}/book-cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgetScannedBookCover(@PathVariable UUID sessionId) {
        scanSessionService.forgetBookCover(sessionId);
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void endScanSession(@PathVariable UUID sessionId) {
        scanSessionService.end(sessionId);
    }

    private ResponseEntity<byte[]> photoOrNotFound(Optional<byte[]> photo) {
        return photo.map(image ->
                        ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(image))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
