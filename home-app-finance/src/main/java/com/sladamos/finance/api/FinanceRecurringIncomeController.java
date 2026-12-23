package com.sladamos.finance.api;

import com.sladamos.finance.api.request.BookRecurringIncomeMonthRequest;
import com.sladamos.finance.api.request.PutRecurringIncomeRequest;
import com.sladamos.finance.api.request.RecurringMonthPath;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.recurring.BookRecurringIncomeMonthCommand;
import com.sladamos.finance.application.recurring.FinanceRecurringIncomeService;
import com.sladamos.finance.application.recurring.PutRecurringIncomeCommand;
import com.sladamos.finance.application.recurring.RecurringIncomeView;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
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
@RequestMapping(path = "/api/finance/recurring-incomes", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance recurring incomes")
public class FinanceRecurringIncomeController {

    private final FinanceRecurringIncomeService financeRecurringIncomeService;
    private final FinanceRecurringIncomeRequestMapper financeRecurringIncomeRequestMapper;
    private final FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper;

    public FinanceRecurringIncomeController(
            FinanceRecurringIncomeService financeRecurringIncomeService,
            FinanceRecurringIncomeRequestMapper financeRecurringIncomeRequestMapper,
            FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper) {
        this.financeRecurringIncomeService = financeRecurringIncomeService;
        this.financeRecurringIncomeRequestMapper = financeRecurringIncomeRequestMapper;
        this.financeRecurringMonthRequestMapper = financeRecurringMonthRequestMapper;
    }

    @GetMapping
    public List<RecurringIncomeView> financeRecurringIncomes() {
        return financeRecurringIncomeService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Created; months due until today wait for a check")
    @ApiResponse(responseCode = "200", description = "Replaced; incomes booked earlier stay as they are")
    public ResponseEntity<Void> putFinanceRecurringIncome(
            @PathVariable UUID id, @RequestBody PutRecurringIncomeRequest request) {
        RecurringIncomeId recurringIncomeId = new RecurringIncomeId(id);
        PutRecurringIncomeCommand command =
                financeRecurringIncomeRequestMapper.putRecurringIncomeCommand(recurringIncomeId, request);
        PutOutcome outcome = financeRecurringIncomeService.put(command);
        return responseOf(outcome);
    }

    @PutMapping("/{id}/booked-months/{month}")
    @ApiResponse(responseCode = "201", description = "Booked with the given date and amount; the next month waits")
    @ApiResponse(responseCode = "200", description = "This month was booked or skipped before")
    public ResponseEntity<Void> putFinanceRecurringIncomeBookedMonth(
            @PathVariable UUID id, @PathVariable String month, @RequestBody BookRecurringIncomeMonthRequest request) {
        RecurringMonthPath path = new RecurringMonthPath(id, month);
        BookRecurringIncomeMonthCommand command =
                financeRecurringIncomeRequestMapper.bookRecurringIncomeMonthCommand(path, request);
        PutOutcome outcome = financeRecurringIncomeService.bookMonth(command);
        return responseOf(outcome);
    }

    @PutMapping("/{id}/skipped-months/{month}")
    @ApiResponse(responseCode = "201", description = "Skipped without booking; the next month waits")
    @ApiResponse(responseCode = "200", description = "This month was booked or skipped before")
    public ResponseEntity<Void> putFinanceRecurringIncomeSkippedMonth(
            @PathVariable UUID id, @PathVariable String month) {
        RecurringIncomeId recurringIncomeId = new RecurringIncomeId(id);
        YearMonth skippedMonth = financeRecurringMonthRequestMapper.month(month);
        PutOutcome outcome = financeRecurringIncomeService.skipMonth(recurringIncomeId, skippedMonth);
        return responseOf(outcome);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Nothing more waits; booked incomes stay")
    public void deleteFinanceRecurringIncome(@PathVariable UUID id) {
        RecurringIncomeId recurringIncomeId = new RecurringIncomeId(id);
        financeRecurringIncomeService.remove(recurringIncomeId);
    }

    private ResponseEntity<Void> responseOf(PutOutcome outcome) {
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }
}
