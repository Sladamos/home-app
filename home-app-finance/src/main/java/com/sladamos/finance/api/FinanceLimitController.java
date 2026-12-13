package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutMonthlyLimitsRequest;
import com.sladamos.finance.application.limit.FinanceLimitService;
import com.sladamos.finance.application.limit.MonthlyLimitsView;
import com.sladamos.finance.application.limit.PutMonthlyLimitsCommand;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/finance/limits", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Finance limits")
public class FinanceLimitController {

    private final FinanceLimitService financeLimitService;
    private final FinanceLimitRequestMapper financeLimitRequestMapper;

    public FinanceLimitController(
            FinanceLimitService financeLimitService, FinanceLimitRequestMapper financeLimitRequestMapper) {
        this.financeLimitService = financeLimitService;
        this.financeLimitRequestMapper = financeLimitRequestMapper;
    }

    @GetMapping
    public MonthlyLimitsView financeLimits() {
        return financeLimitService.current();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The sent limits replaced all previous ones")
    @ApiResponse(responseCode = "422", description = "A limit is for a kind that does not exist")
    public void putFinanceLimits(@RequestBody PutMonthlyLimitsRequest request) {
        PutMonthlyLimitsCommand command = financeLimitRequestMapper.putMonthlyLimitsCommand(request);
        financeLimitService.put(command);
    }
}
