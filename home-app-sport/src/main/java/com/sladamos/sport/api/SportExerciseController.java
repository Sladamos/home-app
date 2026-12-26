package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchExerciseRequest;
import com.sladamos.sport.api.request.PutExerciseRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.gym.ChangeExerciseCommand;
import com.sladamos.sport.application.gym.ExerciseView;
import com.sladamos.sport.application.gym.PutExerciseCommand;
import com.sladamos.sport.application.gym.SportExerciseService;
import com.sladamos.sport.domain.gym.ExerciseId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport/exercises", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport exercises")
public class SportExerciseController {

    private final SportExerciseService sportExerciseService;
    private final SportGymRequestMapper sportGymRequestMapper;

    public SportExerciseController(
            SportExerciseService sportExerciseService, SportGymRequestMapper sportGymRequestMapper) {
        this.sportExerciseService = sportExerciseService;
        this.sportGymRequestMapper = sportGymRequestMapper;
    }

    @GetMapping
    public List<ExerciseView> sportExercises() {
        return sportExerciseService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Exercise added")
    @ApiResponse(responseCode = "200", description = "Exercise replaced")
    public ResponseEntity<ExerciseView> putSportExercise(
            @PathVariable UUID id, @RequestBody PutExerciseRequest request) {
        ExerciseId exerciseId = new ExerciseId(id);
        PutExerciseCommand command = sportGymRequestMapper.putExerciseCommand(exerciseId, request);
        PutOutcome outcome = sportExerciseService.put(command);
        ExerciseView view = sportExerciseService.exercise(exerciseId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public ExerciseView patchSportExercise(@PathVariable UUID id, @RequestBody PatchExerciseRequest request) {
        ExerciseId exerciseId = new ExerciseId(id);
        ChangeExerciseCommand command = sportGymRequestMapper.changeExerciseCommand(exerciseId, request);
        sportExerciseService.change(command);
        return sportExerciseService.exercise(exerciseId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The exercise does not exist any more")
    public void removeSportExercise(@PathVariable UUID id) {
        sportExerciseService.remove(new ExerciseId(id));
    }
}
