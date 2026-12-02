package com.sladamos.book.api;

import com.sladamos.book.api.request.PatchSeriesRequest;
import com.sladamos.book.api.request.PutSeriesRequest;
import com.sladamos.book.api.request.SeriesOrderRequest;
import com.sladamos.book.application.catalog.PutOutcome;
import com.sladamos.book.application.series.PatchSeriesCommand;
import com.sladamos.book.application.series.PutSeriesCommand;
import com.sladamos.book.application.series.ReorderSeriesCommand;
import com.sladamos.book.application.series.SeriesQueries;
import com.sladamos.book.application.series.SeriesService;
import com.sladamos.book.application.series.SeriesView;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesNotFoundException;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/series", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book series")
public class SeriesController {

    private final SeriesService seriesService;

    private final SeriesQueries seriesQueries;

    private final SeriesRequestMapper seriesRequestMapper;

    public SeriesController(
            SeriesService seriesService, SeriesQueries seriesQueries, SeriesRequestMapper seriesRequestMapper) {
        this.seriesService = seriesService;
        this.seriesQueries = seriesQueries;
        this.seriesRequestMapper = seriesRequestMapper;
    }

    @GetMapping
    public List<SeriesView> allSeries() {
        return seriesQueries.all();
    }

    @GetMapping("/{id}")
    public SeriesView series(@PathVariable UUID id) {
        SeriesId seriesId = new SeriesId(id);
        return viewOf(seriesId);
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Series created")
    @ApiResponse(responseCode = "200", description = "Name and main genres replaced")
    public ResponseEntity<SeriesView> putSeries(@PathVariable UUID id, @RequestBody PutSeriesRequest request) {
        SeriesId seriesId = new SeriesId(id);
        PutSeriesCommand command = seriesRequestMapper.putSeriesCommand(seriesId, request);
        PutOutcome outcome = seriesService.put(command);
        SeriesView view = viewOf(seriesId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    @PatchMapping("/{id}")
    @ApiResponse(
            responseCode = "200",
            description = "Sent parts replaced; changed main genres are swapped in every book of the series")
    public SeriesView patchSeries(@PathVariable UUID id, @RequestBody PatchSeriesRequest request) {
        SeriesId seriesId = new SeriesId(id);
        PatchSeriesCommand command = seriesRequestMapper.patchSeriesCommand(seriesId, request);
        seriesService.patch(command);
        return viewOf(seriesId);
    }

    @PutMapping("/{id}/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Parts renumbered in the given order; extras move with the part they follow")
    public void reorderSeries(@PathVariable UUID id, @RequestBody SeriesOrderRequest request) {
        SeriesId seriesId = new SeriesId(id);
        ReorderSeriesCommand command = seriesRequestMapper.reorderSeriesCommand(seriesId, request);
        seriesService.reorder(command);
    }

    private SeriesView viewOf(SeriesId id) {
        return seriesQueries.series(id).orElseThrow(() -> new SeriesNotFoundException(id));
    }
}
