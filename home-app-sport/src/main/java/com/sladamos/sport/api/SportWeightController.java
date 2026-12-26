package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchWeightRequest;
import com.sladamos.sport.api.request.PutWeightRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.health.ChangeWeightCommand;
import com.sladamos.sport.application.health.PutWeightCommand;
import com.sladamos.sport.application.health.SportWeightService;
import com.sladamos.sport.application.health.WeightView;
import com.sladamos.sport.domain.health.WeightId;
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
@RequestMapping(path = "/api/sport/weights", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport weights")
public class SportWeightController {

    private final SportWeightService sportWeightService;
    private final SportHealthRequestMapper sportHealthRequestMapper;

    public SportWeightController(
            SportWeightService sportWeightService, SportHealthRequestMapper sportHealthRequestMapper) {
        this.sportWeightService = sportWeightService;
        this.sportHealthRequestMapper = sportHealthRequestMapper;
    }

    @GetMapping
    public List<WeightView> sportWeights() {
        return sportWeightService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Weight added")
    @ApiResponse(responseCode = "200", description = "Weight replaced")
    @ApiResponse(responseCode = "422", description = "Another weight was already measured that day")
    public ResponseEntity<WeightView> putSportWeight(@PathVariable UUID id, @RequestBody PutWeightRequest request) {
        WeightId weightId = new WeightId(id);
        PutWeightCommand command = sportHealthRequestMapper.putWeightCommand(weightId, request);
        PutOutcome outcome = sportWeightService.put(command);
        WeightView view = sportWeightService.weight(weightId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    @ApiResponse(responseCode = "422", description = "Another weight was already measured that day")
    public WeightView patchSportWeight(@PathVariable UUID id, @RequestBody PatchWeightRequest request) {
        WeightId weightId = new WeightId(id);
        ChangeWeightCommand command = sportHealthRequestMapper.changeWeightCommand(weightId, request);
        sportWeightService.change(command);
        return sportWeightService.weight(weightId);
    }
}
