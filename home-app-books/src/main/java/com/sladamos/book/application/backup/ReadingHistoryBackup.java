package com.sladamos.book.application.backup;

import com.sladamos.book.domain.details.GenreRepository;
import com.sladamos.book.domain.statistics.BookAwardRepository;
import com.sladamos.book.domain.statistics.ReadingChallengeRepository;
import com.sladamos.book.domain.statistics.ReadingTimeSettingsRepository;
import org.springframework.stereotype.Component;

@Component
public class ReadingHistoryBackup {

    private final ReadingChallengeRepository readingChallengeRepository;

    private final BookAwardRepository bookAwardRepository;

    private final ReadingTimeSettingsRepository readingTimeSettingsRepository;

    private final GenreRepository genreRepository;

    public ReadingHistoryBackup(
            ReadingChallengeRepository readingChallengeRepository,
            BookAwardRepository bookAwardRepository,
            ReadingTimeSettingsRepository readingTimeSettingsRepository,
            GenreRepository genreRepository) {
        this.readingChallengeRepository = readingChallengeRepository;
        this.bookAwardRepository = bookAwardRepository;
        this.readingTimeSettingsRepository = readingTimeSettingsRepository;
        this.genreRepository = genreRepository;
    }

    public ReadingHistory current() {
        return new ReadingHistory(
                readingChallengeRepository.all(),
                bookAwardRepository.all(),
                readingTimeSettingsRepository.pace(),
                readingTimeSettingsRepository.chosenFactors());
    }

    public void restore(ReadingHistory history) {
        history.challenges().forEach(readingChallengeRepository::save);
        history.awards().forEach(bookAwardRepository::save);
        history.chosenPace().ifPresent(readingTimeSettingsRepository::changePace);
        history.factors().forEach((genre, factor) -> genreRepository
                .findIdOf(genre)
                .ifPresent(id -> readingTimeSettingsRepository.changeFactor(id, factor)));
    }
}
