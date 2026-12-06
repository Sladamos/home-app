package com.sladamos.book.api;

import com.sladamos.book.api.request.PutReadingChallengeRequest;
import com.sladamos.book.application.statistics.ReadingChallengeService;
import com.sladamos.book.application.statistics.SetReadingChallengeCommand;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/statistics/challenges")
@Tag(name = "Reading challenges")
public class ReadingChallengeController {

    private final ReadingChallengeService readingChallengeService;

    private final StatisticsRequestMapper statisticsRequestMapper;

    public ReadingChallengeController(
            ReadingChallengeService readingChallengeService, StatisticsRequestMapper statisticsRequestMapper) {
        this.readingChallengeService = readingChallengeService;
        this.statisticsRequestMapper = statisticsRequestMapper;
    }

    @PutMapping("/{year}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The goal of the year is set; repeating the call changes nothing")
    public void putReadingChallenge(@PathVariable int year, @RequestBody PutReadingChallengeRequest request) {
        SetReadingChallengeCommand command = statisticsRequestMapper.setReadingChallengeCommand(year, request);
        readingChallengeService.set(command);
    }
}
