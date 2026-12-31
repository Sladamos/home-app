package com.sladamos.trips.api;

import com.sladamos.trips.api.request.PatchStayRequest;
import com.sladamos.trips.api.request.PutStayRequest;
import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.stay.ChangeStayCommand;
import com.sladamos.trips.application.stay.PutStayCommand;
import com.sladamos.trips.application.stay.StayService;
import com.sladamos.trips.application.trip.TripQueryService;
import com.sladamos.trips.application.trip.TripView;
import com.sladamos.trips.domain.stay.StayId;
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

/** Every answer is the whole trip the stay belongs to. */
@RestController
@RequestMapping(path = "/api/trips/stays", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips stays")
public class TripStayController {

    private final StayService stayService;
    private final TripQueryService tripQueryService;
    private final TripsRequestMapper tripsRequestMapper;

    public TripStayController(
            StayService stayService, TripQueryService tripQueryService, TripsRequestMapper tripsRequestMapper) {
        this.stayService = stayService;
        this.tripQueryService = tripQueryService;
        this.tripsRequestMapper = tripsRequestMapper;
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Stay added")
    @ApiResponse(responseCode = "200", description = "The stay already existed and was kept as it was")
    public ResponseEntity<TripView> putTripStay(@PathVariable UUID id, @RequestBody PutStayRequest request) {
        PutStayCommand command = tripsRequestMapper.putStayCommand(new StayId(id), request);
        PutOutcome outcome = stayService.put(command);
        TripView view = tripQueryService.trip(command.tripId());
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    @ApiResponse(responseCode = "409", description = "Somebody changed the stay in the meantime")
    public TripView patchTripStay(@PathVariable UUID id, @RequestBody PatchStayRequest request) {
        ChangeStayCommand command = tripsRequestMapper.changeStayCommand(new StayId(id), request);
        TripId tripId = stayService.change(command);
        return tripQueryService.trip(tripId);
    }
}
