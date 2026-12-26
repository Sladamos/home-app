package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchBloodPressureRequest;
import com.sladamos.sport.api.request.PutBloodPressureRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.health.BloodPressureView;
import com.sladamos.sport.application.health.ChangeBloodPressureCommand;
import com.sladamos.sport.application.health.PutBloodPressureCommand;
import com.sladamos.sport.application.health.SportBloodPressureService;
import com.sladamos.sport.domain.health.BloodPressureId;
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
@RequestMapping(path = "/api/sport/blood-pressures", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport blood pressures")
public class SportBloodPressureController {

    private final SportBloodPressureService sportBloodPressureService;
    private final SportHealthRequestMapper sportHealthRequestMapper;

    public SportBloodPressureController(
            SportBloodPressureService sportBloodPressureService, SportHealthRequestMapper sportHealthRequestMapper) {
        this.sportBloodPressureService = sportBloodPressureService;
        this.sportHealthRequestMapper = sportHealthRequestMapper;
    }

    @GetMapping
    public List<BloodPressureView> sportBloodPressures() {
        return sportBloodPressureService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Blood pressure added")
    @ApiResponse(responseCode = "200", description = "Blood pressure replaced")
    public ResponseEntity<BloodPressureView> putSportBloodPressure(
            @PathVariable UUID id, @RequestBody PutBloodPressureRequest request) {
        BloodPressureId bloodPressureId = new BloodPressureId(id);
        PutBloodPressureCommand command = sportHealthRequestMapper.putBloodPressureCommand(bloodPressureId, request);
        PutOutcome outcome = sportBloodPressureService.put(command);
        BloodPressureView view = sportBloodPressureService.bloodPressure(bloodPressureId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public BloodPressureView patchSportBloodPressure(
            @PathVariable UUID id, @RequestBody PatchBloodPressureRequest request) {
        BloodPressureId bloodPressureId = new BloodPressureId(id);
        ChangeBloodPressureCommand command =
                sportHealthRequestMapper.changeBloodPressureCommand(bloodPressureId, request);
        sportBloodPressureService.change(command);
        return sportBloodPressureService.bloodPressure(bloodPressureId);
    }
}
