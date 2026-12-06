package com.sladamos.book.api;

import com.sladamos.book.api.request.PutReadingPaceRequest;
import com.sladamos.book.application.statistics.ChangeReadingPaceCommand;
import com.sladamos.book.application.statistics.ReadingTimeSettingsService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/statistics/reading-pace")
@Tag(name = "Reading statistics")
public class ReadingPaceController {

    private final ReadingTimeSettingsService readingTimeSettingsService;

    private final StatisticsRequestMapper statisticsRequestMapper;

    public ReadingPaceController(
            ReadingTimeSettingsService readingTimeSettingsService, StatisticsRequestMapper statisticsRequestMapper) {
        this.readingTimeSettingsService = readingTimeSettingsService;
        this.statisticsRequestMapper = statisticsRequestMapper;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Reading time is estimated with this pace from now on")
    public void putReadingPace(@RequestBody PutReadingPaceRequest request) {
        ChangeReadingPaceCommand command = statisticsRequestMapper.changeReadingPaceCommand(request);
        readingTimeSettingsService.changePace(command);
    }
}
