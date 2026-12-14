package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutExpenseTemplateRequest;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.template.ExpenseTemplateView;
import com.sladamos.finance.application.template.FinanceExpenseTemplateService;
import com.sladamos.finance.application.template.PutExpenseTemplateCommand;
import com.sladamos.finance.domain.template.ExpenseTemplateId;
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
@RequestMapping(path = "/api/finance/expense-templates", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance expense templates")
public class FinanceExpenseTemplateController {

    private final FinanceExpenseTemplateService financeExpenseTemplateService;
    private final FinanceExpenseTemplateRequestMapper financeExpenseTemplateRequestMapper;

    public FinanceExpenseTemplateController(
            FinanceExpenseTemplateService financeExpenseTemplateService,
            FinanceExpenseTemplateRequestMapper financeExpenseTemplateRequestMapper) {
        this.financeExpenseTemplateService = financeExpenseTemplateService;
        this.financeExpenseTemplateRequestMapper = financeExpenseTemplateRequestMapper;
    }

    @GetMapping
    public List<ExpenseTemplateView> financeExpenseTemplates() {
        return financeExpenseTemplateService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "The template is created")
    @ApiResponse(responseCode = "200", description = "The template is replaced; expenses made from it stay")
    public ResponseEntity<Void> putFinanceExpenseTemplate(
            @PathVariable UUID id, @RequestBody PutExpenseTemplateRequest request) {
        ExpenseTemplateId expenseTemplateId = new ExpenseTemplateId(id);
        PutExpenseTemplateCommand command =
                financeExpenseTemplateRequestMapper.putExpenseTemplateCommand(expenseTemplateId, request);
        PutOutcome outcome = financeExpenseTemplateService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The template is removed; expenses made from it stay")
    public void deleteFinanceExpenseTemplate(@PathVariable UUID id) {
        ExpenseTemplateId expenseTemplateId = new ExpenseTemplateId(id);
        financeExpenseTemplateService.remove(expenseTemplateId);
    }
}
