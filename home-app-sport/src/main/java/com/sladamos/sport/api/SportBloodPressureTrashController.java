package com.sladamos.sport.api;

import com.sladamos.sport.application.health.SportBloodPressureTrashService;
import com.sladamos.sport.application.health.TrashedBloodPressureView;
import com.sladamos.sport.domain.health.BloodPressureId;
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
@RequestMapping(path = "/api/sport/blood-pressure-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport blood pressure trash")
public class SportBloodPressureTrashController {

    private final SportBloodPressureTrashService sportBloodPressureTrashService;

    public SportBloodPressureTrashController(SportBloodPressureTrashService sportBloodPressureTrashService) {
        this.sportBloodPressureTrashService = sportBloodPressureTrashService;
    }

    @GetMapping
    public List<TrashedBloodPressureView> sportBloodPressureTrash() {
        return sportBloodPressureTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The blood pressure waits in the trash for 30 days")
    public void putSportBloodPressureInTrash(@PathVariable UUID id) {
        sportBloodPressureTrashService.moveToTrash(new BloodPressureId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The blood pressure is back")
    public void restoreSportBloodPressureFromTrash(@PathVariable UUID id) {
        sportBloodPressureTrashService.restore(new BloodPressureId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Blood pressures from the trash do not exist any more")
    public void emptySportBloodPressureTrash() {
        sportBloodPressureTrashService.empty();
    }
}
