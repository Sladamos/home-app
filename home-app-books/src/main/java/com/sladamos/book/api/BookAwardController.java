package com.sladamos.book.api;

import com.sladamos.book.api.request.PutBookAwardRequest;
import com.sladamos.book.application.statistics.BookAwardService;
import com.sladamos.book.application.statistics.ChooseMonthBookCommand;
import com.sladamos.book.application.statistics.ChooseYearBookCommand;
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
@RequestMapping("/api/books/statistics/awards")
@Tag(name = "Book awards")
public class BookAwardController {

    private final BookAwardService bookAwardService;

    private final StatisticsRequestMapper statisticsRequestMapper;

    public BookAwardController(BookAwardService bookAwardService, StatisticsRequestMapper statisticsRequestMapper) {
        this.bookAwardService = bookAwardService;
        this.statisticsRequestMapper = statisticsRequestMapper;
    }

    @PutMapping("/months/{month}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The book of the month (yyyy-MM) is saved")
    @ApiResponse(responseCode = "422", description = "The book was not finished in that month")
    public void putMonthBook(@PathVariable String month, @RequestBody PutBookAwardRequest request) {
        ChooseMonthBookCommand command = statisticsRequestMapper.chooseMonthBookCommand(month, request);
        bookAwardService.chooseMonthBook(command);
    }

    @PutMapping("/years/{year}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The book of the year is saved")
    @ApiResponse(responseCode = "422", description = "The book was not finished in that year")
    public void putYearBook(@PathVariable int year, @RequestBody PutBookAwardRequest request) {
        ChooseYearBookCommand command = statisticsRequestMapper.chooseYearBookCommand(year, request);
        bookAwardService.chooseYearBook(command);
    }
}
