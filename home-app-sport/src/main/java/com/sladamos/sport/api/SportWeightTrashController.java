package com.sladamos.sport.api;

import com.sladamos.sport.application.health.SportWeightTrashService;
import com.sladamos.sport.application.health.TrashedWeightView;
import com.sladamos.sport.domain.health.WeightId;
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
@RequestMapping(path = "/api/sport/weight-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport weight trash")
public class SportWeightTrashController {

    private final SportWeightTrashService sportWeightTrashService;

    public SportWeightTrashController(SportWeightTrashService sportWeightTrashService) {
        this.sportWeightTrashService = sportWeightTrashService;
    }

    @GetMapping
    public List<TrashedWeightView> sportWeightTrash() {
        return sportWeightTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The weight waits in the trash for 30 days")
    public void putSportWeightInTrash(@PathVariable UUID id) {
        sportWeightTrashService.moveToTrash(new WeightId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The weight is back")
    @ApiResponse(responseCode = "422", description = "Another weight was measured that day in the meantime")
    public void restoreSportWeightFromTrash(@PathVariable UUID id) {
        sportWeightTrashService.restore(new WeightId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Weights from the trash do not exist any more")
    public void emptySportWeightTrash() {
        sportWeightTrashService.empty();
    }
}
