package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.statistics.ReadingChallenge;
import com.sladamos.book.domain.statistics.ReadingChallengeRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReadingChallengeService {

    private static final int PAST_YEARS = 3;

    private final ReadingChallengeRepository readingChallengeRepository;

    private final Clock clock;

    public ReadingChallengeService(ReadingChallengeRepository readingChallengeRepository, Clock clock) {
        this.readingChallengeRepository = readingChallengeRepository;
        this.clock = clock;
    }

    public void set(SetReadingChallengeCommand command) {
        readingChallengeRepository.save(command.challenge());
    }

    @Transactional(readOnly = true)
    public ChallengeView view(ReadingLog log, Year year) {
        Optional<ReadingChallenge> challenge = readingChallengeRepository.find(year);
        List<ReadBook> books = log.in(year);
        int pages = books.stream().mapToInt(ReadBook::pages).sum();
        LocalDate today = LocalDate.now(clock);
        boolean running = Year.from(today).equals(year);
        double share = running ? (double) today.getDayOfYear() / year.length() : 1.0;
        Integer goalBooks = challenge.map(ReadingChallenge::books).orElse(null);
        Integer goalPages = challenge.flatMap(ReadingChallenge::pageGoal).orElse(null);
        int planned = goalBooks == null ? 0 : (int) Math.round(goalBooks * share);
        int forecast = (int) Math.round(books.size() / share);
        List<PastChallengeView> past = IntStream.rangeClosed(1, PAST_YEARS)
                .mapToObj(year::minusYears)
                .map(pastYear -> pastView(log, pastYear))
                .toList();
        return new ChallengeView(
                year.getValue(), goalBooks, goalPages, books.size(), pages, planned, forecast, running, past);
    }

    private PastChallengeView pastView(ReadingLog log, Year year) {
        Integer goal = readingChallengeRepository
                .find(year)
                .map(ReadingChallenge::books)
                .orElse(null);
        return new PastChallengeView(year.getValue(), goal, log.in(year).size());
    }
}
