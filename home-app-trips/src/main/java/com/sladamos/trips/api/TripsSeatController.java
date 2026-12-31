package com.sladamos.trips.api;

import com.sladamos.trips.application.person.PersonView;
import com.sladamos.trips.application.person.SeatView;
import com.sladamos.trips.application.person.TripsPeopleService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/trips", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips people")
public class TripsSeatController {

    private final TripsPeopleService tripsPeopleService;

    public TripsSeatController(TripsPeopleService tripsPeopleService) {
        this.tripsPeopleService = tripsPeopleService;
    }

    @GetMapping("/seat")
    @ApiResponse(responseCode = "200", description = "Whose trips this HomeApp shows and who sits at it")
    @ApiResponse(responseCode = "503", description = "The visited trips do not answer")
    public SeatView tripsSeat() {
        return tripsPeopleService.seat();
    }

    @GetMapping("/people")
    @ApiResponse(responseCode = "200", description = "The owner first, then the guests the trips are shared with")
    public List<PersonView> tripsPeople() {
        return tripsPeopleService.people();
    }
}
