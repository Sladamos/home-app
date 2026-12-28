package com.sladamos.sport.api;

import com.sladamos.sport.application.gym.SportWorkoutTrashService;
import com.sladamos.sport.application.gym.TrashedWorkoutView;
import com.sladamos.sport.domain.gym.WorkoutId;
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
@RequestMapping(path = "/api/sport/workout-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport workout trash")
public class SportWorkoutTrashController {

    private final SportWorkoutTrashService sportWorkoutTrashService;

    public SportWorkoutTrashController(SportWorkoutTrashService sportWorkoutTrashService) {
        this.sportWorkoutTrashService = sportWorkoutTrashService;
    }

    @GetMapping
    public List<TrashedWorkoutView> sportWorkoutTrash() {
        return sportWorkoutTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The workout waits in the trash for 30 days")
    public void putSportWorkoutInTrash(@PathVariable UUID id) {
        sportWorkoutTrashService.moveToTrash(new WorkoutId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The workout is back")
    public void restoreSportWorkoutFromTrash(@PathVariable UUID id) {
        sportWorkoutTrashService.restore(new WorkoutId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Workouts from the trash do not exist any more")
    public void emptySportWorkoutTrash() {
        sportWorkoutTrashService.empty();
    }
}
