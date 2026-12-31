package com.sladamos.trips.api;

import com.sladamos.trips.api.request.PatchPlaceMarksRequest;
import com.sladamos.trips.api.request.PatchPlaceRequest;
import com.sladamos.trips.api.request.PutPlaceRequest;
import com.sladamos.trips.api.request.PutPlaceSpotRequest;
import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.place.ChangePlaceCommand;
import com.sladamos.trips.application.place.MarkPlaceCommand;
import com.sladamos.trips.application.place.MovePlaceCommand;
import com.sladamos.trips.application.place.PlaceService;
import com.sladamos.trips.application.place.PutPlaceCommand;
import com.sladamos.trips.application.trip.TripQueryService;
import com.sladamos.trips.application.trip.TripView;
import com.sladamos.trips.domain.place.PlaceId;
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

/** Every answer is the whole trip the place belongs to. */
@RestController
@RequestMapping(path = "/api/trips/places", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips places")
public class TripPlaceController {

    private final PlaceService placeService;
    private final TripQueryService tripQueryService;
    private final TripsRequestMapper tripsRequestMapper;

    public TripPlaceController(
            PlaceService placeService, TripQueryService tripQueryService, TripsRequestMapper tripsRequestMapper) {
        this.placeService = placeService;
        this.tripQueryService = tripQueryService;
        this.tripsRequestMapper = tripsRequestMapper;
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Place added")
    @ApiResponse(responseCode = "200", description = "The place already existed and was kept as it was")
    @ApiResponse(responseCode = "400", description = "The day is not one of the days of the trip")
    public ResponseEntity<TripView> putTripPlace(@PathVariable UUID id, @RequestBody PutPlaceRequest request) {
        PutPlaceCommand command = tripsRequestMapper.putPlaceCommand(new PlaceId(id), request);
        PutOutcome outcome = placeService.put(command);
        TripView view = tripQueryService.trip(command.tripId());
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    @ApiResponse(responseCode = "409", description = "Somebody changed the place in the meantime")
    public TripView patchTripPlace(@PathVariable UUID id, @RequestBody PatchPlaceRequest request) {
        ChangePlaceCommand command = tripsRequestMapper.changePlaceCommand(new PlaceId(id), request);
        TripId tripId = placeService.change(command);
        return tripQueryService.trip(tripId);
    }

    @PutMapping("/{id}/spot")
    @ApiResponse(responseCode = "200", description = "The place moved to the day and position")
    @ApiResponse(responseCode = "409", description = "Somebody changed the place in the meantime")
    public TripView putTripPlaceSpot(@PathVariable UUID id, @RequestBody PutPlaceSpotRequest request) {
        MovePlaceCommand command = tripsRequestMapper.movePlaceCommand(new PlaceId(id), request);
        TripId tripId = placeService.move(command);
        return tripQueryService.trip(tripId);
    }

    @PatchMapping("/{id}/marks")
    @ApiResponse(responseCode = "200", description = "Whether the person at this HomeApp wants to go and has been")
    public TripView patchTripPlaceMarks(@PathVariable UUID id, @RequestBody PatchPlaceMarksRequest request) {
        MarkPlaceCommand command = tripsRequestMapper.markPlaceCommand(new PlaceId(id), request);
        TripId tripId = placeService.mark(command);
        return tripQueryService.trip(tripId);
    }
}
