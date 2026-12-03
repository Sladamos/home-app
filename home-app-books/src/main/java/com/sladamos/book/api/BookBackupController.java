package com.sladamos.book.api;

import com.sladamos.book.application.backup.ExportLibraryCommand;
import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.RestoreLibraryCommand;
import com.sladamos.book.application.backup.RestoredLibrary;
import com.sladamos.book.application.backup.TableLanguage;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/backup")
@Tag(name = "Book backup")
public class BookBackupController {

    private static final String ZIP = "application/zip";

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final String CSV = "text/csv";

    private static final Map<LibraryFileFormat, String> MEDIA_TYPES =
            Map.of(LibraryFileFormat.ZIP, ZIP, LibraryFileFormat.XLSX, XLSX, LibraryFileFormat.CSV, CSV);

    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final LibraryBackupService libraryBackupService;

    private final Clock clock;

    public BookBackupController(LibraryBackupService libraryBackupService, Clock clock) {
        this.libraryBackupService = libraryBackupService;
        this.clock = clock;
    }

    @GetMapping(produces = {ZIP, XLSX, CSV})
    @ApiResponse(
            responseCode = "200",
            description = "The whole library: ZIP with covers to restore everything,"
                    + " or a spreadsheet (XLSX, CSV) to read and edit; trashed books are left out of spreadsheets")
    public ResponseEntity<byte[]> downloadBookBackup(
            @Parameter(description = "File format; ZIP when not given") @RequestParam(defaultValue = "ZIP")
                    LibraryFileFormat format,
            @Parameter(description = "Language of spreadsheet headers and words; EN when not given")
                    @RequestParam(defaultValue = "EN")
                    TableLanguage language) {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        ExportLibraryCommand command = new ExportLibraryCommand(format, language);
        libraryBackupService.export(command, file);
        LocalDateTime now = LocalDateTime.now(clock);
        String fileName =
                "books-" + FILE_TIMESTAMP.format(now) + "." + format.name().toLowerCase(Locale.ROOT);
        ContentDisposition attachment =
                ContentDisposition.attachment().filename(fileName).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .contentType(MediaType.parseMediaType(MEDIA_TYPES.get(format)))
                .body(file.toByteArray());
    }

    @PutMapping(
            consumes = {ZIP, XLSX, CSV, MediaType.APPLICATION_OCTET_STREAM_VALUE},
            produces = "application/json")
    @ApiResponse(
            responseCode = "200",
            description = "Books from a ZIP backup or a spreadsheet (XLSX, CSV) added or replaced;"
                    + " spreadsheet rows without an ID become new books, the same row again replaces its book;"
                    + " lists the loaded books that have no ISBN, in the order of the file")
    @ApiResponse(responseCode = "422", description = "The file is not a backup nor a spreadsheet of books")
    public BookBackupRestoreResponse restoreBookBackup(@RequestBody byte[] file) {
        RestoreLibraryCommand command = new RestoreLibraryCommand(file);
        RestoredLibrary restoredLibrary = libraryBackupService.restore(command);
        List<BookWithoutIsbnResponse> booksWithoutIsbn = restoredLibrary.booksWithoutIsbn().stream()
                .map(book -> new BookWithoutIsbnResponse(
                        book.id().value(), book.title().value()))
                .toList();
        return new BookBackupRestoreResponse(restoredLibrary.books(), booksWithoutIsbn);
    }
}
