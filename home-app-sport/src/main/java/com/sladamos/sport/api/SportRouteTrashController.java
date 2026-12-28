package com.sladamos.sport.api;

import com.sladamos.sport.application.trail.SportRouteTrashService;
import com.sladamos.sport.application.trail.TrashedRouteView;
import com.sladamos.sport.domain.trail.RouteId;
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
@RequestMapping(path = "/api/sport/route-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport route trash")
public class SportRouteTrashController {

    private final SportRouteTrashService sportRouteTrashService;

    public SportRouteTrashController(SportRouteTrashService sportRouteTrashService) {
        this.sportRouteTrashService = sportRouteTrashService;
    }

    @GetMapping
    public List<TrashedRouteView> sportRouteTrash() {
        return sportRouteTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The route waits in the trash for 30 days")
    public void putSportRouteInTrash(@PathVariable UUID id) {
        sportRouteTrashService.moveToTrash(new RouteId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The route is back")
    public void restoreSportRouteFromTrash(@PathVariable UUID id) {
        sportRouteTrashService.restore(new RouteId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Routes from the trash do not exist any more")
    public void emptySportRouteTrash() {
        sportRouteTrashService.empty();
    }
}
