package com.sladamos.book.api;

import com.sladamos.book.api.request.PutReadingTimeRequest;
import com.sladamos.book.application.statistics.ChangeReadingTimeCommand;
import com.sladamos.book.application.statistics.ReadingTimeSettingsService;
import com.sladamos.book.application.statistics.ReadingTimeSettingsView;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/settings/reading-time", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Library settings")
public class ReadingTimeSettingsController {

    private final ReadingTimeSettingsService readingTimeSettingsService;

    private final StatisticsRequestMapper statisticsRequestMapper;

    public ReadingTimeSettingsController(
            ReadingTimeSettingsService readingTimeSettingsService, StatisticsRequestMapper statisticsRequestMapper) {
        this.readingTimeSettingsService = readingTimeSettingsService;
        this.statisticsRequestMapper = statisticsRequestMapper;
    }

    @GetMapping
    public ReadingTimeSettingsView readingTimeSettings() {
        return readingTimeSettingsService.settings();
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Pace and genre factors are replaced; a genre left out goes back to its default factor")
    public void putReadingTimeSettings(@RequestBody PutReadingTimeRequest request) {
        ChangeReadingTimeCommand command = statisticsRequestMapper.changeReadingTimeCommand(request);
        readingTimeSettingsService.change(command);
    }
}
