package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchSwimRequest;
import com.sladamos.sport.api.request.PutSwimRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.swim.ChangeSwimCommand;
import com.sladamos.sport.application.swim.PutSwimCommand;
import com.sladamos.sport.application.swim.SportSwimService;
import com.sladamos.sport.application.swim.SwimView;
import com.sladamos.sport.domain.swim.SwimId;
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
@RequestMapping(path = "/api/sport/swims", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport swims")
public class SportSwimController {

    private final SportSwimService sportSwimService;
    private final SportSwimRequestMapper sportSwimRequestMapper;

    public SportSwimController(SportSwimService sportSwimService, SportSwimRequestMapper sportSwimRequestMapper) {
        this.sportSwimService = sportSwimService;
        this.sportSwimRequestMapper = sportSwimRequestMapper;
    }

    @GetMapping
    public List<SwimView> sportSwims() {
        return sportSwimService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Swim added")
    @ApiResponse(responseCode = "200", description = "Swim replaced")
    public ResponseEntity<SwimView> putSportSwim(@PathVariable UUID id, @RequestBody PutSwimRequest request) {
        SwimId swimId = new SwimId(id);
        PutSwimCommand command = sportSwimRequestMapper.putSwimCommand(swimId, request);
        PutOutcome outcome = sportSwimService.put(command);
        SwimView view = sportSwimService.swim(swimId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public SwimView patchSportSwim(@PathVariable UUID id, @RequestBody PatchSwimRequest request) {
        SwimId swimId = new SwimId(id);
        ChangeSwimCommand command = sportSwimRequestMapper.changeSwimCommand(swimId, request);
        sportSwimService.change(command);
        return sportSwimService.swim(swimId);
    }
}
