package com.sladamos.core.backup.api;

import com.sladamos.core.ModuleBackupFile;
import com.sladamos.core.backup.application.IncompleteBackupException;
import com.sladamos.core.backup.application.WholeBackupService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/backup")
@Tag(name = "Whole backup")
public class WholeBackupController {

    private static final Logger log = LoggerFactory.getLogger(WholeBackupController.class);
    private static final MediaType ZIP = MediaType.parseMediaType("application/zip");

    private final WholeBackupService wholeBackupService;

    public WholeBackupController(WholeBackupService wholeBackupService) {
        this.wholeBackupService = wholeBackupService;
    }

    @GetMapping
    public ResponseEntity<byte[]> downloadWholeBackup() {
        ModuleBackupFile backup = wholeBackupService.create();
        ContentDisposition attachment =
                ContentDisposition.attachment().filename(backup.name()).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .contentType(ZIP)
                .body(backup.content());
    }

    @ExceptionHandler
    public ResponseEntity<ProblemDetail> nameTheMissingModule(IncompleteBackupException exception) {
        log.warn("The backup of everything was not made", exception);
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setProperty("moduleId", exception.moduleId());
        problem.setProperty("messageKey", exception.reason().messageKey());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
