package com.sladamos.organizer.api;

import com.sladamos.organizer.application.backup.OrganizerArchiveService;
import com.sladamos.organizer.application.backup.OrganizerBackupFile;
import com.sladamos.organizer.application.backup.OrganizerBackupSummaryView;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizer/backup")
@Tag(name = "Organizer backup")
public class OrganizerBackupController {

    private static final String ZIP = "application/zip";

    private final OrganizerArchiveService organizerArchiveService;

    public OrganizerBackupController(OrganizerArchiveService organizerArchiveService) {
        this.organizerArchiveService = organizerArchiveService;
    }

    @GetMapping(produces = ZIP)
    @ApiResponse(
            responseCode = "200",
            description = "One file with everything the organizer keeps, photos and PDFs included")
    public ResponseEntity<byte[]> downloadOrganizerBackup() {
        OrganizerBackupFile backup = organizerArchiveService.create();
        ContentDisposition attachment =
                ContentDisposition.attachment().filename(backup.name()).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .contentType(MediaType.parseMediaType(ZIP))
                .body(backup.content());
    }

    @PostMapping(
            path = "/summary",
            consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(responseCode = "200", description = "What the file contains, without changing anything")
    @ApiResponse(responseCode = "422", description = "The file is not a backup of organizer")
    public OrganizerBackupSummaryView inspectOrganizerBackup(@RequestBody byte[] file) {
        return organizerArchiveService.summaryOf(file);
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Everything was replaced with the content of the file;"
                    + " the previous state was saved in the backup folder first")
    @ApiResponse(responseCode = "422", description = "The file is not a backup of organizer")
    public void restoreOrganizerBackup(@RequestBody byte[] file) {
        organizerArchiveService.restore(file);
    }
}
