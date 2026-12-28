package com.sladamos.sport.api;

import com.sladamos.sport.application.backup.SportBackupFile;
import com.sladamos.sport.application.backup.SportBackupService;
import com.sladamos.sport.application.backup.SportBackupSummaryView;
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
@RequestMapping("/api/sport/backup")
@Tag(name = "Sport backup")
public class SportBackupController {

    private static final String ZIP = "application/zip";

    private final SportBackupService sportBackupService;

    public SportBackupController(SportBackupService sportBackupService) {
        this.sportBackupService = sportBackupService;
    }

    @GetMapping(produces = ZIP)
    @ApiResponse(responseCode = "200", description = "One file with everything sport keeps")
    public ResponseEntity<byte[]> downloadSportBackup() {
        SportBackupFile backup = sportBackupService.create();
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
    @ApiResponse(responseCode = "422", description = "The file is not a backup of sport")
    public SportBackupSummaryView inspectSportBackup(@RequestBody byte[] file) {
        return sportBackupService.summaryOf(file);
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Everything was replaced with the content of the file;"
                    + " the previous state was saved in the backup folder first")
    @ApiResponse(responseCode = "422", description = "The file is not a backup of sport")
    public void restoreSportBackup(@RequestBody byte[] file) {
        sportBackupService.restore(file);
    }
}
