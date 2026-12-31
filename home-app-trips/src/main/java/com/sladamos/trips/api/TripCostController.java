package com.sladamos.trips.api;

import com.sladamos.trips.api.request.PatchCostRequest;
import com.sladamos.trips.api.request.PutCostRequest;
import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.cost.ChangeCostCommand;
import com.sladamos.trips.application.cost.CostService;
import com.sladamos.trips.application.cost.PutCostCommand;
import com.sladamos.trips.application.trip.TripQueryService;
import com.sladamos.trips.application.trip.TripView;
import com.sladamos.trips.domain.cost.CostId;
import com.sladamos.trips.domain.trip.TripId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Every answer is the whole trip the cost belongs to. */
@RestController
@RequestMapping(path = "/api/trips/costs", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips costs")
public class TripCostController {

    private final CostService costService;
    private final TripQueryService tripQueryService;
    private final TripsRequestMapper tripsRequestMapper;

    public TripCostController(
            CostService costService, TripQueryService tripQueryService, TripsRequestMapper tripsRequestMapper) {
        this.costService = costService;
        this.tripQueryService = tripQueryService;
        this.tripsRequestMapper = tripsRequestMapper;
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Cost added")
    @ApiResponse(responseCode = "200", description = "The cost already existed and was kept as it was")
    public ResponseEntity<TripView> putTripCost(@PathVariable UUID id, @RequestBody PutCostRequest request) {
        PutCostCommand command = tripsRequestMapper.putCostCommand(new CostId(id), request);
        PutOutcome outcome = costService.put(command);
        TripView view = tripQueryService.trip(command.tripId());
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    @ApiResponse(responseCode = "409", description = "Somebody changed the cost in the meantime")
    public TripView patchTripCost(@PathVariable UUID id, @RequestBody PatchCostRequest request) {
        ChangeCostCommand command = tripsRequestMapper.changeCostCommand(new CostId(id), request);
        TripId tripId = costService.change(command);
        return tripQueryService.trip(tripId);
    }
}
