package com.sladamos.book.api;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/genres", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book genres")
public class GenreController {

    private final GenreQueries genreQueries;

    public GenreController(GenreQueries genreQueries) {
        this.genreQueries = genreQueries;
    }

    @GetMapping
    public List<GenreView> genres() {
        return genreQueries.all();
    }
}
