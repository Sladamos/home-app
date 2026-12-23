package com.sladamos.finance.api;

import com.sladamos.finance.api.request.GoalEntryPath;
import com.sladamos.finance.api.request.PutGoalEntryRequest;
import com.sladamos.finance.api.request.PutGoalRequest;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.goal.FinanceGoalService;
import com.sladamos.finance.application.goal.GoalView;
import com.sladamos.finance.application.goal.PutGoalCommand;
import com.sladamos.finance.application.goal.PutGoalEntryCommand;
import com.sladamos.finance.domain.goal.GoalEntryId;
import com.sladamos.finance.domain.goal.GoalId;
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
@RequestMapping(path = "/api/finance/goals", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance goals")
public class FinanceGoalController {

    private final FinanceGoalService financeGoalService;
    private final FinanceGoalRequestMapper financeGoalRequestMapper;

    public FinanceGoalController(
            FinanceGoalService financeGoalService, FinanceGoalRequestMapper financeGoalRequestMapper) {
        this.financeGoalService = financeGoalService;
        this.financeGoalRequestMapper = financeGoalRequestMapper;
    }

    @GetMapping
    public List<GoalView> financeGoals() {
        return financeGoalService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Goal created")
    @ApiResponse(responseCode = "200", description = "Goal changed, its entries stay")
    public ResponseEntity<Void> putFinanceGoal(@PathVariable UUID id, @RequestBody PutGoalRequest request) {
        GoalId goalId = new GoalId(id);
        PutGoalCommand command = financeGoalRequestMapper.putGoalCommand(goalId, request);
        PutOutcome outcome = financeGoalService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The goal and its entries do not exist any more")
    public void deleteFinanceGoal(@PathVariable UUID id) {
        GoalId goalId = new GoalId(id);
        financeGoalService.remove(goalId);
    }

    @PutMapping("/{id}/entries/{entryId}")
    @ApiResponse(responseCode = "201", description = "Entry created")
    @ApiResponse(responseCode = "200", description = "Entry replaced")
    public ResponseEntity<Void> putFinanceGoalEntry(
            @PathVariable UUID id, @PathVariable UUID entryId, @RequestBody PutGoalEntryRequest request) {
        GoalEntryPath path = new GoalEntryPath(id, entryId);
        PutGoalEntryCommand command = financeGoalRequestMapper.putGoalEntryCommand(path, request);
        PutOutcome outcome = financeGoalService.putEntry(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping("/{id}/entries/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The entry does not exist any more")
    public void deleteFinanceGoalEntry(@PathVariable UUID id, @PathVariable UUID entryId) {
        GoalId goalId = new GoalId(id);
        GoalEntryId goalEntryId = new GoalEntryId(entryId);
        financeGoalService.removeEntry(goalId, goalEntryId);
    }
}
