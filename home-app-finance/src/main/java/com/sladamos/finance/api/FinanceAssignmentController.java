package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutAssignmentRequest;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.assignment.AssignmentView;
import com.sladamos.finance.application.assignment.FinanceAssignmentService;
import com.sladamos.finance.application.assignment.PutAssignmentCommand;
import com.sladamos.finance.domain.assignment.AssignmentId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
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
@RequestMapping(path = "/api/finance/assignments", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance assignments")
public class FinanceAssignmentController {

    private final FinanceAssignmentService financeAssignmentService;
    private final FinanceAssignmentRequestMapper financeAssignmentRequestMapper;

    public FinanceAssignmentController(
            FinanceAssignmentService financeAssignmentService,
            FinanceAssignmentRequestMapper financeAssignmentRequestMapper) {
        this.financeAssignmentService = financeAssignmentService;
        this.financeAssignmentRequestMapper = financeAssignmentRequestMapper;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Every assignment, the newest first")
    public List<AssignmentView> financeAssignments() {
        return financeAssignmentService.newestFirst();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Assignment created")
    @ApiResponse(responseCode = "200", description = "Assignment replaced")
    public ResponseEntity<Void> putFinanceAssignment(@PathVariable UUID id, @RequestBody PutAssignmentRequest request) {
        AssignmentId assignmentId = new AssignmentId(id);
        PutAssignmentCommand command = financeAssignmentRequestMapper.putAssignmentCommand(assignmentId, request);
        PutOutcome outcome = financeAssignmentService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The assignment does not exist any more")
    public void deleteFinanceAssignment(@PathVariable UUID id) {
        AssignmentId assignmentId = new AssignmentId(id);
        financeAssignmentService.remove(assignmentId);
    }
}
