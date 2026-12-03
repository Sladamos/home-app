package com.sladamos.book.api;

import com.sladamos.book.api.request.PatchGenreRequest;
import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreService;
import com.sladamos.book.application.genre.GenreView;
import com.sladamos.book.application.genre.MergeGenresCommand;
import com.sladamos.book.application.genre.RenameGenreCommand;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/genres", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book genres")
public class GenreController {

    private final GenreQueries genreQueries;

    private final GenreService genreService;

    private final GenreRequestMapper genreRequestMapper;

    public GenreController(
            GenreQueries genreQueries, GenreService genreService, GenreRequestMapper genreRequestMapper) {
        this.genreQueries = genreQueries;
        this.genreService = genreService;
        this.genreRequestMapper = genreRequestMapper;
    }

    @GetMapping
    public List<GenreView> genres() {
        return genreQueries.all();
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Genre renamed in every book and series that has it")
    @ApiResponse(responseCode = "422", description = "Another genre already has this name; merge them instead")
    public void renameGenre(@PathVariable UUID id, @RequestBody PatchGenreRequest request) {
        RenameGenreCommand command = genreRequestMapper.renameGenreCommand(id, request);
        genreService.rename(command);
    }

    @PutMapping("/{id}/merged-into/{targetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "Books and series of the genre get the target genre and the genre is removed; repeating"
                    + " the call after a merge changes nothing")
    public void mergeGenre(@PathVariable UUID id, @PathVariable UUID targetId) {
        MergeGenresCommand command = genreRequestMapper.mergeGenresCommand(id, targetId);
        genreService.merge(command);
    }
}
