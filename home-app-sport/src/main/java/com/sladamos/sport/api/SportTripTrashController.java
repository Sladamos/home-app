package com.sladamos.sport.api;

import com.sladamos.sport.application.trail.SportTripTrashService;
import com.sladamos.sport.application.trail.TrashedTripView;
import com.sladamos.sport.domain.trail.TripId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport/trip-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport trip trash")
public class SportTripTrashController {

    private final SportTripTrashService sportTripTrashService;

    public SportTripTrashController(SportTripTrashService sportTripTrashService) {
        this.sportTripTrashService = sportTripTrashService;
    }

    @GetMapping
    public List<TrashedTripView> sportTripTrash() {
        return sportTripTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The trip waits in the trash for 30 days")
    public void putSportTripInTrash(@PathVariable UUID id) {
        sportTripTrashService.moveToTrash(new TripId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The trip is back")
    public void restoreSportTripFromTrash(@PathVariable UUID id) {
        sportTripTrashService.restore(new TripId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Trips from the trash do not exist any more")
    public void emptySportTripTrash() {
        sportTripTrashService.empty();
    }
}
