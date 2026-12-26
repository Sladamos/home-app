package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchWorkoutRequest;
import com.sladamos.sport.api.request.PutWorkoutRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.gym.ChangeWorkoutCommand;
import com.sladamos.sport.application.gym.PutWorkoutCommand;
import com.sladamos.sport.application.gym.SportWorkoutService;
import com.sladamos.sport.application.gym.WorkoutView;
import com.sladamos.sport.domain.gym.WorkoutId;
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
@RequestMapping(path = "/api/sport/workouts", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport workouts")
public class SportWorkoutController {

    private final SportWorkoutService sportWorkoutService;
    private final SportGymRequestMapper sportGymRequestMapper;

    public SportWorkoutController(
            SportWorkoutService sportWorkoutService, SportGymRequestMapper sportGymRequestMapper) {
        this.sportWorkoutService = sportWorkoutService;
        this.sportGymRequestMapper = sportGymRequestMapper;
    }

    @GetMapping
    public List<WorkoutView> sportWorkouts() {
        return sportWorkoutService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Workout added")
    @ApiResponse(responseCode = "200", description = "Workout replaced")
    public ResponseEntity<WorkoutView> putSportWorkout(@PathVariable UUID id, @RequestBody PutWorkoutRequest request) {
        WorkoutId workoutId = new WorkoutId(id);
        PutWorkoutCommand command = sportGymRequestMapper.putWorkoutCommand(workoutId, request);
        PutOutcome outcome = sportWorkoutService.put(command);
        WorkoutView view = sportWorkoutService.workout(workoutId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public WorkoutView patchSportWorkout(@PathVariable UUID id, @RequestBody PatchWorkoutRequest request) {
        WorkoutId workoutId = new WorkoutId(id);
        ChangeWorkoutCommand command = sportGymRequestMapper.changeWorkoutCommand(workoutId, request);
        sportWorkoutService.change(command);
        return sportWorkoutService.workout(workoutId);
    }
}
