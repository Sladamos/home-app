package com.sladamos.trips.api;

import com.sladamos.trips.application.cost.RateView;
import com.sladamos.trips.application.cost.TripsRateService;
import com.sladamos.trips.domain.cost.CurrencyCode;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/trips/rates", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips rates")
public class TripsRateController {

    private final TripsRateService tripsRateService;

    public TripsRateController(TripsRateService tripsRateService) {
        this.tripsRateService = tripsRateService;
    }

    @GetMapping("/{currency}")
    @ApiResponse(responseCode = "200", description = "How many złoty one unit was worth at the bank lately")
    @ApiResponse(responseCode = "422", description = "The bank does not know the currency")
    @ApiResponse(responseCode = "503", description = "The bank does not answer")
    public RateView tripsRate(@PathVariable String currency) {
        return tripsRateService.rateOf(new CurrencyCode(currency));
    }
}
