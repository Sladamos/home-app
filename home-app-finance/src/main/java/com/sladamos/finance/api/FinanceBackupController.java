package com.sladamos.finance.api;

import com.sladamos.finance.application.backup.FinanceBackupFile;
import com.sladamos.finance.application.backup.FinanceBackupService;
import com.sladamos.finance.application.backup.FinanceBackupSummaryView;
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
@RequestMapping(path = "/api/finance/backup", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance backup")
public class FinanceBackupController {

    private final FinanceBackupService financeBackupService;

    public FinanceBackupController(FinanceBackupService financeBackupService) {
        this.financeBackupService = financeBackupService;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "One file with everything finance keeps")
    public ResponseEntity<byte[]> downloadFinanceBackup() {
        FinanceBackupFile backup = financeBackupService.create();
        ContentDisposition attachment =
                ContentDisposition.attachment().filename(backup.name()).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(backup.content());
    }

    @PostMapping(path = "/summary", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ApiResponse(responseCode = "200", description = "What the file contains, without changing anything")
    @ApiResponse(responseCode = "422", description = "The file is not a backup of finance")
    public FinanceBackupSummaryView inspectFinanceBackup(@RequestBody byte[] file) {
        return financeBackupService.summaryOf(file);
    }

    @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Everything was replaced with the content of the file;"
                    + " the previous state was saved in the backup folder first")
    @ApiResponse(responseCode = "422", description = "The file is not a backup of finance")
    public void restoreFinanceBackup(@RequestBody byte[] file) {
        financeBackupService.restore(file);
    }
}
