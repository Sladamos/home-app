package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchRouteRequest;
import com.sladamos.sport.api.request.PutRouteRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.trail.ChangeRouteCommand;
import com.sladamos.sport.application.trail.PutRouteCommand;
import com.sladamos.sport.application.trail.RouteView;
import com.sladamos.sport.application.trail.SportRouteService;
import com.sladamos.sport.domain.trail.RouteId;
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
@RequestMapping(path = "/api/sport/routes", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport routes")
public class SportRouteController {

    private final SportRouteService sportRouteService;
    private final SportTrailRequestMapper sportTrailRequestMapper;

    public SportRouteController(SportRouteService sportRouteService, SportTrailRequestMapper sportTrailRequestMapper) {
        this.sportRouteService = sportRouteService;
        this.sportTrailRequestMapper = sportTrailRequestMapper;
    }

    @GetMapping
    public List<RouteView> sportRoutes() {
        return sportRouteService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Route added")
    @ApiResponse(responseCode = "200", description = "Route replaced")
    public ResponseEntity<RouteView> putSportRoute(@PathVariable UUID id, @RequestBody PutRouteRequest request) {
        RouteId routeId = new RouteId(id);
        PutRouteCommand command = sportTrailRequestMapper.putRouteCommand(routeId, request);
        PutOutcome outcome = sportRouteService.put(command);
        RouteView view = sportRouteService.route(routeId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public RouteView patchSportRoute(@PathVariable UUID id, @RequestBody PatchRouteRequest request) {
        RouteId routeId = new RouteId(id);
        ChangeRouteCommand command = sportTrailRequestMapper.changeRouteCommand(routeId, request);
        sportRouteService.change(command);
        return sportRouteService.route(routeId);
    }
}
