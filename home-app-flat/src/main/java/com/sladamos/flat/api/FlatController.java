package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PatchFlatRequest;
import com.sladamos.flat.api.request.PutFlatRatingRequest;
import com.sladamos.flat.api.request.PutFlatRequest;
import com.sladamos.flat.api.request.PutVisitCheckRequest;
import com.sladamos.flat.application.PutOutcome;
import com.sladamos.flat.application.flat.ChangeFlatCommand;
import com.sladamos.flat.application.flat.FlatOpinionService;
import com.sladamos.flat.application.flat.FlatService;
import com.sladamos.flat.application.flat.FlatView;
import com.sladamos.flat.application.flat.PutFlatCommand;
import com.sladamos.flat.application.flat.RateFlatCommand;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.rating.Stars;
import com.sladamos.flat.domain.visit.VisitCheck;
import com.sladamos.flat.domain.visit.VisitCheckId;
import com.sladamos.flat.domain.visit.VisitQuestion;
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
@RequestMapping(path = "/api/flat/flats", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Flats")
public class FlatController {

    private final FlatService flatService;
    private final FlatOpinionService flatOpinionService;
    private final FlatRequestMapper flatRequestMapper;

    public FlatController(
            FlatService flatService, FlatOpinionService flatOpinionService, FlatRequestMapper flatRequestMapper) {
        this.flatService = flatService;
        this.flatOpinionService = flatOpinionService;
        this.flatRequestMapper = flatRequestMapper;
    }

    @GetMapping
    public List<FlatView> flats() {
        return flatService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Flat added")
    @ApiResponse(responseCode = "200", description = "Flat replaced; ratings, checks, photos and the plan stay")
    public ResponseEntity<Void> putFlat(@PathVariable UUID id, @RequestBody PutFlatRequest request) {
        PutFlatCommand command = flatRequestMapper.putFlatCommand(new FlatId(id), request);
        PutOutcome outcome = flatService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void patchFlat(@PathVariable UUID id, @RequestBody PatchFlatRequest request) {
        ChangeFlatCommand command = flatRequestMapper.changeFlatCommand(new FlatId(id), request);
        flatService.change(command);
    }

    @PutMapping("/{id}/rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rateFlat(@PathVariable UUID id, @RequestBody PutFlatRatingRequest request) {
        Stars stars = new Stars(request.stars());
        flatOpinionService.rate(new RateFlatCommand(new FlatId(id), stars));
    }

    @PutMapping("/{id}/checks/{question}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void answerVisitQuestion(
            @PathVariable UUID id, @PathVariable VisitQuestion question, @RequestBody PutVisitCheckRequest request) {
        VisitCheckId checkId = new VisitCheckId(new FlatId(id), question);
        flatOpinionService.answer(new VisitCheck(checkId, request.answer()));
    }

    @DeleteMapping("/{id}/checks/{question}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgetVisitAnswer(@PathVariable UUID id, @PathVariable VisitQuestion question) {
        flatOpinionService.forgetAnswer(new VisitCheckId(new FlatId(id), question));
    }
}
