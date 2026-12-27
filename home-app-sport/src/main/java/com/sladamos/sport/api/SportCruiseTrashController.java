package com.sladamos.sport.api;

import com.sladamos.sport.application.sailing.SportCruiseTrashService;
import com.sladamos.sport.application.sailing.TrashedCruiseView;
import com.sladamos.sport.domain.sailing.CruiseId;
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
@RequestMapping(path = "/api/sport/cruise-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport cruise trash")
public class SportCruiseTrashController {

    private final SportCruiseTrashService sportCruiseTrashService;

    public SportCruiseTrashController(SportCruiseTrashService sportCruiseTrashService) {
        this.sportCruiseTrashService = sportCruiseTrashService;
    }

    @GetMapping
    public List<TrashedCruiseView> sportCruiseTrash() {
        return sportCruiseTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The cruise waits with its logbook in the trash for 30 days")
    public void putSportCruiseInTrash(@PathVariable UUID id) {
        sportCruiseTrashService.moveToTrash(new CruiseId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The cruise is back")
    public void restoreSportCruiseFromTrash(@PathVariable UUID id) {
        sportCruiseTrashService.restore(new CruiseId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Cruises from the trash do not exist any more")
    public void emptySportCruiseTrash() {
        sportCruiseTrashService.empty();
    }
}
