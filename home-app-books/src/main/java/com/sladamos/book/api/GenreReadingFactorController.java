package com.sladamos.book.api;

import com.sladamos.book.api.request.PutReadingFactorRequest;
import com.sladamos.book.application.statistics.ChangeReadingFactorCommand;
import com.sladamos.book.application.statistics.ReadingTimeSettingsService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/genres/{id}/reading-factor")
@Tag(name = "Book genres")
public class GenreReadingFactorController {

    private final ReadingTimeSettingsService readingTimeSettingsService;

    private final GenreRequestMapper genreRequestMapper;

    public GenreReadingFactorController(
            ReadingTimeSettingsService readingTimeSettingsService, GenreRequestMapper genreRequestMapper) {
        this.readingTimeSettingsService = readingTimeSettingsService;
        this.genreRequestMapper = genreRequestMapper;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Books of the genre are read this many times as long as a novel; the default factor"
                    + " stops being remembered")
    @ApiResponse(responseCode = "404", description = "No such genre")
    public void putReadingFactor(@PathVariable UUID id, @RequestBody PutReadingFactorRequest request) {
        ChangeReadingFactorCommand command = genreRequestMapper.changeReadingFactorCommand(id, request);
        readingTimeSettingsService.changeFactor(command);
    }
}
