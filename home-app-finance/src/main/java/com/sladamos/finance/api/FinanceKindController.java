package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PatchExpenseKindRequest;
import com.sladamos.finance.api.request.PutExpenseKindRequest;
import com.sladamos.finance.api.request.PutHighlightedKindsRequest;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.kind.ExpenseKindView;
import com.sladamos.finance.application.kind.FinanceKindService;
import com.sladamos.finance.application.kind.HighlightKindsCommand;
import com.sladamos.finance.application.kind.HighlightedKindsView;
import com.sladamos.finance.application.kind.PatchExpenseKindCommand;
import com.sladamos.finance.application.kind.PutExpenseKindCommand;
import com.sladamos.finance.domain.kind.ExpenseKindId;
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
@RequestMapping(path = "/api/finance", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance expense kinds")
public class FinanceKindController {

    private final FinanceKindService financeKindService;
    private final FinanceKindRequestMapper financeKindRequestMapper;

    public FinanceKindController(
            FinanceKindService financeKindService, FinanceKindRequestMapper financeKindRequestMapper) {
        this.financeKindService = financeKindService;
        this.financeKindRequestMapper = financeKindRequestMapper;
    }

    @GetMapping("/kinds")
    public List<ExpenseKindView> financeKinds() {
        return financeKindService.all();
    }

    @PutMapping("/kinds/{id}")
    @ApiResponse(responseCode = "201", description = "Kind created at the end of the list")
    @ApiResponse(responseCode = "200", description = "Name, icon and purpose replaced")
    public ResponseEntity<ExpenseKindView> putFinanceKind(
            @PathVariable UUID id, @RequestBody PutExpenseKindRequest request) {
        ExpenseKindId kindId = new ExpenseKindId(id);
        PutExpenseKindCommand command = financeKindRequestMapper.putExpenseKindCommand(kindId, request);
        PutOutcome outcome = financeKindService.put(command);
        ExpenseKindView view = financeKindService.kind(kindId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/kinds/{id}")
    @ApiResponse(responseCode = "200", description = "Sent fields replaced")
    public ExpenseKindView patchFinanceKind(@PathVariable UUID id, @RequestBody PatchExpenseKindRequest request) {
        ExpenseKindId kindId = new ExpenseKindId(id);
        PatchExpenseKindCommand command = financeKindRequestMapper.patchExpenseKindCommand(kindId, request);
        financeKindService.patch(command);
        return financeKindService.kind(kindId);
    }

    @DeleteMapping("/kinds/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The kind does not exist any more")
    @ApiResponse(responseCode = "422", description = "The kind is used by expenses and can only be archived")
    public void deleteFinanceKind(@PathVariable UUID id) {
        ExpenseKindId kindId = new ExpenseKindId(id);
        financeKindService.remove(kindId);
    }

    @GetMapping("/highlighted-kinds")
    public HighlightedKindsView financeHighlightedKinds() {
        return financeKindService.highlighted();
    }

    @PutMapping("/highlighted-kinds")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The start page shows the sent kinds")
    public void putFinanceHighlightedKinds(@RequestBody PutHighlightedKindsRequest request) {
        HighlightKindsCommand command = financeKindRequestMapper.highlightKindsCommand(request);
        financeKindService.highlight(command);
    }
}
