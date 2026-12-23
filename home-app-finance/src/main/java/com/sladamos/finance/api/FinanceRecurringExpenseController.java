package com.sladamos.finance.api;

import com.sladamos.finance.api.request.BookRecurringMonthRequest;
import com.sladamos.finance.api.request.PutRecurringExpenseRequest;
import com.sladamos.finance.api.request.RecurringMonthPath;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.recurring.BookRecurringExpenseMonthCommand;
import com.sladamos.finance.application.recurring.FinanceRecurringExpenseService;
import com.sladamos.finance.application.recurring.PutRecurringExpenseCommand;
import com.sladamos.finance.application.recurring.RecurringExpenseView;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.YearMonth;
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
@RequestMapping(path = "/api/finance/recurring-expenses", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance recurring expenses")
public class FinanceRecurringExpenseController {

    private final FinanceRecurringExpenseService financeRecurringExpenseService;
    private final FinanceRecurringExpenseRequestMapper financeRecurringExpenseRequestMapper;
    private final FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper;

    public FinanceRecurringExpenseController(
            FinanceRecurringExpenseService financeRecurringExpenseService,
            FinanceRecurringExpenseRequestMapper financeRecurringExpenseRequestMapper,
            FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper) {
        this.financeRecurringExpenseService = financeRecurringExpenseService;
        this.financeRecurringExpenseRequestMapper = financeRecurringExpenseRequestMapper;
        this.financeRecurringMonthRequestMapper = financeRecurringMonthRequestMapper;
    }

    @GetMapping
    public List<RecurringExpenseView> financeRecurringExpenses() {
        return financeRecurringExpenseService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Created; months due until today wait for a check")
    @ApiResponse(responseCode = "200", description = "Replaced; expenses booked earlier stay as they are")
    public ResponseEntity<Void> putFinanceRecurringExpense(
            @PathVariable UUID id, @RequestBody PutRecurringExpenseRequest request) {
        RecurringExpenseId recurringExpenseId = new RecurringExpenseId(id);
        PutRecurringExpenseCommand command =
                financeRecurringExpenseRequestMapper.putRecurringExpenseCommand(recurringExpenseId, request);
        PutOutcome outcome = financeRecurringExpenseService.put(command);
        return responseOf(outcome);
    }

    @PutMapping("/{id}/booked-months/{month}")
    @ApiResponse(responseCode = "201", description = "Booked with the given date and amount; the next month waits")
    @ApiResponse(responseCode = "200", description = "This month was booked or skipped before")
    public ResponseEntity<Void> putFinanceRecurringExpenseBookedMonth(
            @PathVariable UUID id, @PathVariable String month, @RequestBody BookRecurringMonthRequest request) {
        RecurringMonthPath path = new RecurringMonthPath(id, month);
        BookRecurringExpenseMonthCommand command =
                financeRecurringExpenseRequestMapper.bookRecurringExpenseMonthCommand(path, request);
        PutOutcome outcome = financeRecurringExpenseService.bookMonth(command);
        return responseOf(outcome);
    }

    @PutMapping("/{id}/skipped-months/{month}")
    @ApiResponse(responseCode = "201", description = "Skipped without booking; the next month waits")
    @ApiResponse(responseCode = "200", description = "This month was booked or skipped before")
    public ResponseEntity<Void> putFinanceRecurringExpenseSkippedMonth(
            @PathVariable UUID id, @PathVariable String month) {
        RecurringExpenseId recurringExpenseId = new RecurringExpenseId(id);
        YearMonth skippedMonth = financeRecurringMonthRequestMapper.month(month);
        PutOutcome outcome = financeRecurringExpenseService.skipMonth(recurringExpenseId, skippedMonth);
        return responseOf(outcome);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Nothing more waits; booked expenses stay")
    public void deleteFinanceRecurringExpense(@PathVariable UUID id) {
        RecurringExpenseId recurringExpenseId = new RecurringExpenseId(id);
        financeRecurringExpenseService.remove(recurringExpenseId);
    }

    private ResponseEntity<Void> responseOf(PutOutcome outcome) {
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }
}
