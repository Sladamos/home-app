package com.sladamos.book.application.statistics;

import com.sladamos.book.application.backup.ReadingHistoryBackup;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.statistics.InMemoryBookAwardRepository;
import com.sladamos.book.domain.statistics.InMemoryReadingChallengeRepository;
import com.sladamos.book.domain.statistics.InMemoryReadingTimeSettingsRepository;
import java.time.Clock;

public class InMemoryReadingStatistics {

    private final InMemoryGenreCatalog genreCatalog = new InMemoryGenreCatalog();

    private final InMemoryReadingChallengeRepository readingChallengeRepository =
            new InMemoryReadingChallengeRepository();

    private final InMemoryBookAwardRepository bookAwardRepository = new InMemoryBookAwardRepository();

    private final InMemoryReadingTimeSettingsRepository readingTimeSettingsRepository =
            new InMemoryReadingTimeSettingsRepository(genreCatalog);

    public InMemoryGenreCatalog genreCatalog() {
        return genreCatalog;
    }

    public InMemoryReadingChallengeRepository readingChallengeRepository() {
        return readingChallengeRepository;
    }

    public InMemoryBookAwardRepository bookAwardRepository() {
        return bookAwardRepository;
    }

    public InMemoryReadingTimeSettingsRepository readingTimeSettingsRepository() {
        return readingTimeSettingsRepository;
    }

    public ReadingTimeSettingsService readingTimeSettingsService() {
        return new ReadingTimeSettingsService(readingTimeSettingsRepository, genreCatalog, new DefaultReadingFactors());
    }

    public ReadingLogReader readingLogReader(BookRepository bookRepository) {
        return new ReadingLogReader(bookRepository, readingTimeSettingsService());
    }

    public BookAwardService bookAwardService(BookRepository bookRepository, Clock clock) {
        return new BookAwardService(
                bookAwardRepository,
                readingLogReader(bookRepository),
                new AwardRanking(),
                new AwardedBookCheck(bookRepository),
                clock);
    }

    public ReadingStatisticsService readingStatisticsService(BookRepository bookRepository, Clock clock) {
        AwardRanking awardRanking = new AwardRanking();
        YearAwardsReader yearAwardsReader = new YearAwardsReader(
                bookAwardRepository, bookRepository, awardRanking, new AwardedBookCheck(bookRepository), clock);
        ReadingChallengeService readingChallengeService =
                new ReadingChallengeService(readingChallengeRepository, clock);
        return new ReadingStatisticsService(
                readingLogReader(bookRepository),
                readingTimeSettingsService(),
                yearAwardsReader,
                readingChallengeService,
                awardRanking,
                clock);
    }

    public ReadingHistoryBackup historyBackup() {
        return new ReadingHistoryBackup(
                readingChallengeRepository, bookAwardRepository, readingTimeSettingsRepository, genreCatalog);
    }
}
