package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchTripRequest;
import com.sladamos.sport.api.request.PutTripRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.trail.ChangeTripCommand;
import com.sladamos.sport.application.trail.PutTripCommand;
import com.sladamos.sport.application.trail.SportTripService;
import com.sladamos.sport.application.trail.TripView;
import com.sladamos.sport.domain.trail.TripId;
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
@RequestMapping(path = "/api/sport/trips", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport trips")
public class SportTripController {

    private final SportTripService sportTripService;
    private final SportTrailRequestMapper sportTrailRequestMapper;

    public SportTripController(SportTripService sportTripService, SportTrailRequestMapper sportTrailRequestMapper) {
        this.sportTripService = sportTripService;
        this.sportTrailRequestMapper = sportTrailRequestMapper;
    }

    @GetMapping
    public List<TripView> sportTrips() {
        return sportTripService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Trip added")
    @ApiResponse(responseCode = "200", description = "Trip replaced")
    public ResponseEntity<TripView> putSportTrip(@PathVariable UUID id, @RequestBody PutTripRequest request) {
        TripId tripId = new TripId(id);
        PutTripCommand command = sportTrailRequestMapper.putTripCommand(tripId, request);
        PutOutcome outcome = sportTripService.put(command);
        TripView view = sportTripService.trip(tripId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public TripView patchSportTrip(@PathVariable UUID id, @RequestBody PatchTripRequest request) {
        TripId tripId = new TripId(id);
        ChangeTripCommand command = sportTrailRequestMapper.changeTripCommand(tripId, request);
        sportTripService.change(command);
        return sportTripService.trip(tripId);
    }
}
