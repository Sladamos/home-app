package com.sladamos.book.application.statistics;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import com.sladamos.book.domain.statistics.ReadingTimeSettingsRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReadingTimeSettingsService {

    private final ReadingTimeSettingsRepository readingTimeSettingsRepository;

    private final GenreQueries genreQueries;

    private final DefaultReadingFactors defaultReadingFactors;

    public ReadingTimeSettingsService(
            ReadingTimeSettingsRepository readingTimeSettingsRepository,
            GenreQueries genreQueries,
            DefaultReadingFactors defaultReadingFactors) {
        this.readingTimeSettingsRepository = readingTimeSettingsRepository;
        this.genreQueries = genreQueries;
        this.defaultReadingFactors = defaultReadingFactors;
    }

    @Transactional(readOnly = true)
    public ReadingTimeSettingsView settings() {
        GenreReadingFactors factors = currentFactors();
        List<GenreView> genres = genreQueries.all();
        List<GenreReadingFactorView> genreFactors =
                genres.stream().map(genre -> factorView(genre, factors)).toList();
        ReadingPace pace = readingTimeSettingsRepository.pace();
        return new ReadingTimeSettingsView(pace, genreFactors);
    }

    public void change(ChangeReadingTimeCommand command) {
        readingTimeSettingsRepository.changePace(command.pace());
        List<GenreView> genres = genreQueries.all();
        genres.forEach(genre -> changeFactor(genre, command.factors()));
    }

    @Transactional(readOnly = true)
    public ReadingTimeEstimate estimate() {
        ReadingPace pace = readingTimeSettingsRepository.pace();
        GenreReadingFactors factors = currentFactors();
        return new PagesReadingTimeEstimate(pace, factors);
    }

    private GenreReadingFactors currentFactors() {
        Map<Genre, ReadingFactor> chosen = readingTimeSettingsRepository.chosenFactors();
        return new GenreReadingFactors(chosen, defaultReadingFactors);
    }

    private GenreReadingFactorView factorView(GenreView genre, GenreReadingFactors factors) {
        Genre name = new Genre(genre.name());
        ReadingFactor factor = factors.of(name);
        ReadingFactor defaultFactor = defaultReadingFactors.of(name);
        return new GenreReadingFactorView(genre.id(), genre.name(), factor.value(), defaultFactor.value());
    }

    private void changeFactor(GenreView genre, Map<GenreId, ReadingFactor> chosen) {
        GenreId id = new GenreId(genre.id());
        ReadingFactor factor = chosen.get(id);
        ReadingFactor defaultFactor = defaultReadingFactors.of(new Genre(genre.name()));
        if (factor == null || factor.equals(defaultFactor)) {
            readingTimeSettingsRepository.resetFactor(id);
            return;
        }
        readingTimeSettingsRepository.changeFactor(id, factor);
    }
}
