package com.sladamos.book.api;

import com.sladamos.book.api.request.PatchGenreRequest;
import com.sladamos.book.api.request.PutReadingFactorRequest;
import com.sladamos.book.application.genre.MergeGenresCommand;
import com.sladamos.book.application.genre.RenameGenreCommand;
import com.sladamos.book.application.statistics.ChangeReadingFactorCommand;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.statistics.ReadingFactor;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class GenreRequestMapper {

    public RenameGenreCommand renameGenreCommand(UUID id, PatchGenreRequest request) {
        GenreId genre = new GenreId(id);
        Genre name = new Genre(request.name());
        return new RenameGenreCommand(genre, name);
    }

    public ChangeReadingFactorCommand changeReadingFactorCommand(UUID id, PutReadingFactorRequest request) {
        GenreId genre = new GenreId(id);
        ReadingFactor factor = new ReadingFactor(request.factor());
        return new ChangeReadingFactorCommand(genre, factor);
    }

    public MergeGenresCommand mergeGenresCommand(UUID id, UUID targetId) {
        GenreId genre = new GenreId(id);
        GenreId target = new GenreId(targetId);
        return new MergeGenresCommand(genre, target);
    }
}
