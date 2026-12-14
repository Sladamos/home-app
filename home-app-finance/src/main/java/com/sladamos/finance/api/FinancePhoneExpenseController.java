package com.sladamos.finance.api;

import com.sladamos.finance.application.phone.FinancePhoneExpenseService;
import com.sladamos.finance.application.phone.PhoneExpenseView;
import com.sladamos.finance.domain.phone.PhoneExpenseId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/finance/phone-expenses", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance phone expenses")
public class FinancePhoneExpenseController {

    private final FinancePhoneExpenseService financePhoneExpenseService;

    public FinancePhoneExpenseController(FinancePhoneExpenseService financePhoneExpenseService) {
        this.financePhoneExpenseService = financePhoneExpenseService;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Expenses written on a phone and not approved yet, oldest first")
    public List<PhoneExpenseView> financePhoneExpenses() {
        return financePhoneExpenseService.waiting();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The expense does not wait any more")
    public void deleteFinancePhoneExpense(@PathVariable UUID id) {
        PhoneExpenseId phoneExpenseId = new PhoneExpenseId(id);
        financePhoneExpenseService.remove(phoneExpenseId);
    }
}
