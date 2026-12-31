package com.sladamos.trips.api;

import com.sladamos.trips.application.backup.TripsBackupFile;
import com.sladamos.trips.application.backup.TripsBackupService;
import com.sladamos.trips.application.backup.TripsBackupSummaryView;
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
@RequestMapping("/api/trips/backup")
@Tag(name = "Trips backup")
public class TripsBackupController {

    private static final String ZIP = "application/zip";

    private final TripsBackupService tripsBackupService;

    public TripsBackupController(TripsBackupService tripsBackupService) {
        this.tripsBackupService = tripsBackupService;
    }

    @GetMapping(produces = ZIP)
    @ApiResponse(responseCode = "200", description = "One file with everything about trips")
    public ResponseEntity<byte[]> downloadTripsBackup() {
        TripsBackupFile backup = tripsBackupService.create();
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
    @ApiResponse(responseCode = "422", description = "The file is not a backup of trips")
    public TripsBackupSummaryView inspectTripsBackup(@RequestBody byte[] file) {
        return tripsBackupService.summaryOf(file);
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Everything was replaced with the content of the file;"
                    + " the previous state was saved in the backup folder first")
    @ApiResponse(
            responseCode = "422",
            description = "The file is not a backup of trips, or the trips are visited as a guest")
    public void restoreTripsBackup(@RequestBody byte[] file) {
        tripsBackupService.restore(file);
    }
}
