package com.sladamos.book.api;

import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.application.backup.RestoreLibraryCommand;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/backup")
@Tag(name = "Book backup")
public class BookBackupController {

    private static final String ZIP = "application/zip";

    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final LibraryBackupService libraryBackupService;

    private final Clock clock;

    public BookBackupController(LibraryBackupService libraryBackupService, Clock clock) {
        this.libraryBackupService = libraryBackupService;
        this.clock = clock;
    }

    @GetMapping(produces = ZIP)
    public ResponseEntity<byte[]> downloadBookBackup() {
        ByteArrayOutputStream archive = new ByteArrayOutputStream();
        libraryBackupService.export(archive);
        LocalDateTime now = LocalDateTime.now(clock);
        String fileName = "books-" + FILE_TIMESTAMP.format(now) + ".zip";
        ContentDisposition attachment =
                ContentDisposition.attachment().filename(fileName).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .body(archive.toByteArray());
    }

    @PutMapping(consumes = ZIP, produces = "application/json")
    public BookBackupRestoreResponse restoreBookBackup(@RequestBody byte[] archive) {
        InputStream archiveStream = new ByteArrayInputStream(archive);
        RestoreLibraryCommand command = new RestoreLibraryCommand(archiveStream);
        int restoredBooks = libraryBackupService.restore(command);
        return new BookBackupRestoreResponse(restoredBooks);
    }
}
