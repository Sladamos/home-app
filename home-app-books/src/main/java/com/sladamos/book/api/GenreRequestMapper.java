package com.sladamos.book.api;

import com.sladamos.book.api.request.PatchGenreRequest;
import com.sladamos.book.application.genre.MergeGenresCommand;
import com.sladamos.book.application.genre.RenameGenreCommand;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class GenreRequestMapper {

    public RenameGenreCommand renameGenreCommand(UUID id, PatchGenreRequest request) {
        GenreId genre = new GenreId(id);
        Genre name = new Genre(request.name());
        return new RenameGenreCommand(genre, name);
    }

    public MergeGenresCommand mergeGenresCommand(UUID id, UUID targetId) {
        GenreId genre = new GenreId(id);
        GenreId target = new GenreId(targetId);
        return new MergeGenresCommand(genre, target);
    }
}
