package com.sladamos.book.application.statistics;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.details.GenreNotFoundException;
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
    public ReadingPace pace() {
        return readingTimeSettingsRepository.pace();
    }

    public void changePace(ChangeReadingPaceCommand command) {
        readingTimeSettingsRepository.changePace(command.pace());
    }

    public void changeFactor(ChangeReadingFactorCommand command) {
        GenreView genre = genreOf(command.genre());
        ReadingFactor defaultFactor = defaultReadingFactors.of(new Genre(genre.name()));
        if (command.factor().equals(defaultFactor)) {
            readingTimeSettingsRepository.resetFactor(command.genre());
            return;
        }
        readingTimeSettingsRepository.changeFactor(command.genre(), command.factor());
    }

    @Transactional(readOnly = true)
    public ReadingTimeEstimate estimate() {
        ReadingPace pace = readingTimeSettingsRepository.pace();
        Map<Genre, ReadingFactor> chosen = readingTimeSettingsRepository.chosenFactors();
        GenreReadingFactors factors = new GenreReadingFactors(chosen, defaultReadingFactors);
        return new PagesReadingTimeEstimate(pace, factors);
    }

    private GenreView genreOf(GenreId id) {
        List<GenreView> genres = genreQueries.all();
        return genres.stream()
                .filter(genre -> genre.id().equals(id.value()))
                .findFirst()
                .orElseThrow(() -> new GenreNotFoundException(id));
    }
}
