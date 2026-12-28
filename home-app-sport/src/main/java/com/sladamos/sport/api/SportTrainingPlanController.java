package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchTrainingPlanRequest;
import com.sladamos.sport.api.request.PutTrainingPlanRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.gym.ChangeTrainingPlanCommand;
import com.sladamos.sport.application.gym.PutTrainingPlanCommand;
import com.sladamos.sport.application.gym.SportTrainingPlanService;
import com.sladamos.sport.application.gym.TrainingPlanView;
import com.sladamos.sport.domain.gym.TrainingPlanId;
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
@RequestMapping(path = "/api/sport/plans", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport training plans")
public class SportTrainingPlanController {

    private final SportTrainingPlanService sportTrainingPlanService;
    private final SportGymRequestMapper sportGymRequestMapper;

    public SportTrainingPlanController(
            SportTrainingPlanService sportTrainingPlanService, SportGymRequestMapper sportGymRequestMapper) {
        this.sportTrainingPlanService = sportTrainingPlanService;
        this.sportGymRequestMapper = sportGymRequestMapper;
    }

    @GetMapping
    public List<TrainingPlanView> sportPlans() {
        return sportTrainingPlanService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Plan added")
    @ApiResponse(responseCode = "200", description = "Plan replaced")
    public ResponseEntity<TrainingPlanView> putSportPlan(
            @PathVariable UUID id, @RequestBody PutTrainingPlanRequest request) {
        TrainingPlanId planId = new TrainingPlanId(id);
        PutTrainingPlanCommand command = sportGymRequestMapper.putPlanCommand(planId, request);
        PutOutcome outcome = sportTrainingPlanService.put(command);
        TrainingPlanView view = sportTrainingPlanService.plan(planId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public TrainingPlanView patchSportPlan(@PathVariable UUID id, @RequestBody PatchTrainingPlanRequest request) {
        TrainingPlanId planId = new TrainingPlanId(id);
        ChangeTrainingPlanCommand command = sportGymRequestMapper.changePlanCommand(planId, request);
        sportTrainingPlanService.change(command);
        return sportTrainingPlanService.plan(planId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The plan does not exist any more; its workouts stay")
    public void removeSportPlan(@PathVariable UUID id) {
        sportTrainingPlanService.remove(new TrainingPlanId(id));
    }
}
