package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PatchAccountRequest;
import com.sladamos.finance.api.request.PutAccountOrderRequest;
import com.sladamos.finance.api.request.PutAccountRequest;
import com.sladamos.finance.api.request.PutDepositEndRequest;
import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.application.account.AccountView;
import com.sladamos.finance.application.account.ChangeAccountOrderCommand;
import com.sladamos.finance.application.account.EndDepositCommand;
import com.sladamos.finance.application.account.FinanceAccountService;
import com.sladamos.finance.application.account.FinanceDepositService;
import com.sladamos.finance.application.account.PatchAccountCommand;
import com.sladamos.finance.application.account.PutAccountCommand;
import com.sladamos.finance.domain.account.AccountId;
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
@RequestMapping(path = "/api/finance/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance accounts")
public class FinanceAccountController {

    private final FinanceAccountService financeAccountService;
    private final FinanceDepositService financeDepositService;
    private final FinanceAccountRequestMapper financeAccountRequestMapper;

    public FinanceAccountController(
            FinanceAccountService financeAccountService,
            FinanceDepositService financeDepositService,
            FinanceAccountRequestMapper financeAccountRequestMapper) {
        this.financeAccountService = financeAccountService;
        this.financeDepositService = financeDepositService;
        this.financeAccountRequestMapper = financeAccountRequestMapper;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Accounts and cash in the order chosen by the owner")
    public List<AccountView> financeAccounts() {
        return financeAccountService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Account created at the end of the list")
    @ApiResponse(responseCode = "200", description = "Name, icon and type replaced")
    public ResponseEntity<AccountView> putFinanceAccount(
            @PathVariable UUID id, @RequestBody PutAccountRequest request) {
        AccountId accountId = new AccountId(id);
        PutAccountCommand command = financeAccountRequestMapper.putAccountCommand(accountId, request);
        PutOutcome outcome = financeAccountService.put(command);
        AccountView view = financeAccountService.account(accountId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "Sent fields replaced")
    public AccountView patchFinanceAccount(@PathVariable UUID id, @RequestBody PatchAccountRequest request) {
        AccountId accountId = new AccountId(id);
        PatchAccountCommand command = financeAccountRequestMapper.patchAccountCommand(accountId, request);
        financeAccountService.patch(command);
        return financeAccountService.account(accountId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The account does not exist any more")
    @ApiResponse(responseCode = "422", description = "The account has operations and can only be archived")
    public void deleteFinanceAccount(@PathVariable UUID id) {
        AccountId accountId = new AccountId(id);
        financeAccountService.remove(accountId);
    }

    @PutMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The accounts are kept in the sent order")
    public void putFinanceAccountOrder(@RequestBody PutAccountOrderRequest request) {
        ChangeAccountOrderCommand command = financeAccountRequestMapper.changeAccountOrderCommand(request);
        financeAccountService.changeOrder(command);
    }

    @PutMapping("/{id}/deposit-end")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "The money and the interest are on the target account and the deposit is archived;"
                    + " repeating the call with the same ids changes nothing")
    public void putFinanceDepositEnd(@PathVariable UUID id, @RequestBody PutDepositEndRequest request) {
        AccountId depositId = new AccountId(id);
        EndDepositCommand command = financeAccountRequestMapper.endDepositCommand(depositId, request);
        financeDepositService.end(command);
    }
}
