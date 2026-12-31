package com.sladamos.trips.api;

import com.sladamos.trips.api.request.PatchTripRequest;
import com.sladamos.trips.api.request.PutTripRequest;
import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.trip.ChangeTripCommand;
import com.sladamos.trips.application.trip.PutTripCommand;
import com.sladamos.trips.application.trip.TripQueryService;
import com.sladamos.trips.application.trip.TripService;
import com.sladamos.trips.application.trip.TripSummaryView;
import com.sladamos.trips.application.trip.TripView;
import com.sladamos.trips.domain.trip.TripId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/trips/trips", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips")
public class TripController {

    private final TripService tripService;
    private final TripQueryService tripQueryService;
    private final TripsRequestMapper tripsRequestMapper;

    public TripController(
            TripService tripService, TripQueryService tripQueryService, TripsRequestMapper tripsRequestMapper) {
        this.tripService = tripService;
        this.tripQueryService = tripQueryService;
        this.tripsRequestMapper = tripsRequestMapper;
    }

    @GetMapping
    public List<TripSummaryView> trips() {
        return tripQueryService.trips();
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The trip with its places, stays, costs and settlement")
    @ApiResponse(responseCode = "404", description = "No such trip, or it is in the trash")
    public TripView trip(@PathVariable UUID id) {
        return tripQueryService.trip(new TripId(id));
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Trip added")
    @ApiResponse(responseCode = "200", description = "The trip already existed and was kept as it was")
    public ResponseEntity<TripView> putTrip(@PathVariable UUID id, @RequestBody PutTripRequest request) {
        TripId tripId = new TripId(id);
        PutTripCommand command = tripsRequestMapper.putTripCommand(tripId, request);
        PutOutcome outcome = tripService.put(command);
        TripView view = tripQueryService.trip(tripId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    @ApiResponse(responseCode = "409", description = "Somebody changed the trip in the meantime")
    public TripView patchTrip(@PathVariable UUID id, @RequestBody PatchTripRequest request) {
        TripId tripId = new TripId(id);
        ChangeTripCommand command = tripsRequestMapper.changeTripCommand(tripId, request);
        tripService.change(command);
        return tripQueryService.trip(tripId);
    }
}
