package com.sladamos.book.application.genre;

import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.details.GenreNotFoundException;
import com.sladamos.book.domain.details.GenreRepository;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GenreService {

    private final GenreRepository genreRepository;

    public GenreService(GenreRepository genreRepository) {
        this.genreRepository = genreRepository;
    }

    public void rename(RenameGenreCommand command) {
        ensureExists(command.id());
        Optional<GenreId> sameName = genreRepository.findIdOf(command.name());
        sameName.filter(other -> !other.equals(command.id())).ifPresent(other -> {
            throw new BookRuleViolationException("book.genre.nameTaken");
        });
        genreRepository.rename(command.id(), command.name());
    }

    public void merge(MergeGenresCommand command) {
        if (command.genre().equals(command.into())) {
            throw new BookRuleViolationException("book.genre.mergeIntoItself");
        }
        ensureExists(command.into());
        if (!genreRepository.exists(command.genre())) {
            return;
        }
        genreRepository.moveBooksAndSeries(command.genre(), command.into());
        genreRepository.remove(command.genre());
    }

    private void ensureExists(GenreId id) {
        if (!genreRepository.exists(id)) {
            throw new GenreNotFoundException(id);
        }
    }
}
