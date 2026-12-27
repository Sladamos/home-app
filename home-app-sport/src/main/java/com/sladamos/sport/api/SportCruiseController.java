package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchCruiseRequest;
import com.sladamos.sport.api.request.PutCruiseRequest;
import com.sladamos.sport.api.request.PutLogbookEntryRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.sailing.ChangeCruiseCommand;
import com.sladamos.sport.application.sailing.CruiseView;
import com.sladamos.sport.application.sailing.PutCruiseCommand;
import com.sladamos.sport.application.sailing.PutLogbookEntryCommand;
import com.sladamos.sport.application.sailing.RemoveLogbookEntryCommand;
import com.sladamos.sport.application.sailing.SportCruiseService;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.LogbookEntry;
import com.sladamos.sport.domain.sailing.LogbookEntryId;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport/cruises", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport cruises")
public class SportCruiseController {

    private final SportCruiseService sportCruiseService;
    private final SportSailingRequestMapper sportSailingRequestMapper;

    public SportCruiseController(
            SportCruiseService sportCruiseService, SportSailingRequestMapper sportSailingRequestMapper) {
        this.sportCruiseService = sportCruiseService;
        this.sportSailingRequestMapper = sportSailingRequestMapper;
    }

    @GetMapping
    public List<CruiseView> sportCruises() {
        return sportCruiseService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Cruise added")
    @ApiResponse(responseCode = "200", description = "Cruise replaced, its logbook kept")
    public ResponseEntity<CruiseView> putSportCruise(@PathVariable UUID id, @RequestBody PutCruiseRequest request) {
        CruiseId cruiseId = new CruiseId(id);
        PutCruiseCommand command = sportSailingRequestMapper.putCruiseCommand(cruiseId, request);
        PutOutcome outcome = sportCruiseService.put(command);
        return answer(cruiseId, outcome);
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The sent parts replaced, the rest kept")
    public CruiseView patchSportCruise(@PathVariable UUID id, @RequestBody PatchCruiseRequest request) {
        CruiseId cruiseId = new CruiseId(id);
        ChangeCruiseCommand command = sportSailingRequestMapper.changeCruiseCommand(cruiseId, request);
        sportCruiseService.change(command);
        return sportCruiseService.cruise(cruiseId);
    }

    @PutMapping("/{id}/logbook/{entryId}")
    @ApiResponse(responseCode = "201", description = "Logbook entry added")
    @ApiResponse(responseCode = "200", description = "Logbook entry replaced")
    public ResponseEntity<CruiseView> putSportLogbookEntry(
            @PathVariable UUID id, @PathVariable UUID entryId, @RequestBody PutLogbookEntryRequest request) {
        CruiseId cruiseId = new CruiseId(id);
        LogbookEntry entry = sportSailingRequestMapper.logbookEntryOf(new LogbookEntryId(entryId), request);
        PutLogbookEntryCommand command = new PutLogbookEntryCommand(cruiseId, entry);
        PutOutcome outcome = sportCruiseService.putEntry(command);
        return answer(cruiseId, outcome);
    }

    @DeleteMapping("/{id}/logbook/{entryId}")
    @ApiResponse(responseCode = "200", description = "Logbook entry removed for good")
    public CruiseView removeSportLogbookEntry(@PathVariable UUID id, @PathVariable UUID entryId) {
        CruiseId cruiseId = new CruiseId(id);
        RemoveLogbookEntryCommand command = new RemoveLogbookEntryCommand(cruiseId, new LogbookEntryId(entryId));
        sportCruiseService.removeEntry(command);
        return sportCruiseService.cruise(cruiseId);
    }

    private ResponseEntity<CruiseView> answer(CruiseId cruiseId, PutOutcome outcome) {
        CruiseView view = sportCruiseService.cruise(cruiseId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }
}
