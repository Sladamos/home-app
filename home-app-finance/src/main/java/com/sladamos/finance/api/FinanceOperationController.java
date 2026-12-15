package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PatchOperationRequest;
import com.sladamos.finance.api.request.PutOperationRequest;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.operation.FinanceJoinService;
import com.sladamos.finance.application.operation.FinanceOperationService;
import com.sladamos.finance.application.operation.JoinOperationsCommand;
import com.sladamos.finance.application.operation.OperationView;
import com.sladamos.finance.application.operation.PatchOperationCommand;
import com.sladamos.finance.application.operation.PutOperationCommand;
import com.sladamos.finance.domain.operation.OperationId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/finance/operations", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance operations")
public class FinanceOperationController {

    private final FinanceOperationService financeOperationService;
    private final FinanceJoinService financeJoinService;
    private final FinanceOperationRequestMapper financeOperationRequestMapper;

    public FinanceOperationController(
            FinanceOperationService financeOperationService,
            FinanceJoinService financeJoinService,
            FinanceOperationRequestMapper financeOperationRequestMapper) {
        this.financeOperationService = financeOperationService;
        this.financeJoinService = financeJoinService;
        this.financeOperationRequestMapper = financeOperationRequestMapper;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Every operation, the newest first")
    public List<OperationView> financeOperations() {
        return financeOperationService.newestFirst();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Operation created")
    @ApiResponse(responseCode = "200", description = "Operation replaced")
    public ResponseEntity<OperationView> putFinanceOperation(
            @PathVariable UUID id, @RequestBody PutOperationRequest request) {
        OperationId operationId = new OperationId(id);
        PutOperationCommand command = financeOperationRequestMapper.putOperationCommand(operationId, request);
        PutOutcome outcome = financeOperationService.put(command);
        OperationView view = financeOperationService.operation(operationId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Sent fields replaced, a sent flow as a whole")
    public OperationView patchFinanceOperation(@PathVariable UUID id, @RequestBody PatchOperationRequest request) {
        OperationId operationId = new OperationId(id);
        PatchOperationCommand command = financeOperationRequestMapper.patchOperationCommand(operationId, request);
        financeOperationService.patch(command);
        return financeOperationService.operation(operationId);
    }

    @PutMapping("/{keptId}/joined-operations/{joinedId}")
    @ApiResponse(responseCode = "200", description = "The joined expense is now part of the kept one")
    public OperationView putFinanceJoinedOperation(@PathVariable UUID keptId, @PathVariable UUID joinedId) {
        OperationId kept = new OperationId(keptId);
        JoinOperationsCommand command = new JoinOperationsCommand(kept, new OperationId(joinedId));
        financeJoinService.join(command);
        return financeOperationService.operation(kept);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The operation does not exist any more")
    public void deleteFinanceOperation(@PathVariable UUID id) {
        OperationId operationId = new OperationId(id);
        financeOperationService.remove(operationId);
    }
}
