package com.sladamos.book.api;

import com.sladamos.book.application.statistics.ReadingStatisticsQuery;
import com.sladamos.book.application.statistics.ReadingStatisticsService;
import com.sladamos.book.application.statistics.ReadingStatisticsView;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/statistics", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Reading statistics")
public class ReadingStatisticsController {

    private final ReadingStatisticsService readingStatisticsService;

    private final StatisticsRequestMapper statisticsRequestMapper;

    public ReadingStatisticsController(
            ReadingStatisticsService readingStatisticsService, StatisticsRequestMapper statisticsRequestMapper) {
        this.readingStatisticsService = readingStatisticsService;
        this.statisticsRequestMapper = statisticsRequestMapper;
    }

    @GetMapping
    public ReadingStatisticsView readingStatistics(
            @Parameter(description = "Year of the statistics; every year when not given")
                    @RequestParam(required = false)
                    Integer year) {
        ReadingStatisticsQuery query = statisticsRequestMapper.statisticsQuery(year);
        return readingStatisticsService.statistics(query);
    }
}
