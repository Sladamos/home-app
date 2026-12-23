package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.statistics.AwardChoice;
import com.sladamos.book.domain.statistics.AwardPeriod;
import com.sladamos.book.domain.statistics.AwardedBook;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.BookAwardRepository;
import java.time.Clock;
import java.time.Year;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookAwardService {

    private final BookAwardRepository bookAwardRepository;

    private final ReadingLogReader readingLogReader;

    private final AwardRanking awardRanking;

    private final AwardedBookCheck awardedBookCheck;

    private final Clock clock;

    public BookAwardService(
            BookAwardRepository bookAwardRepository,
            ReadingLogReader readingLogReader,
            AwardRanking awardRanking,
            AwardedBookCheck awardedBookCheck,
            Clock clock) {
        this.bookAwardRepository = bookAwardRepository;
        this.readingLogReader = readingLogReader;
        this.awardRanking = awardRanking;
        this.awardedBookCheck = awardedBookCheck;
        this.clock = clock;
    }

    public void settleEndedPeriods() {
        ReadingLog log = readingLogReader.read();
        forgetAwardsOfBooksReadAnotherTime(log);
        YearMonth currentMonth = YearMonth.now(clock);
        log.all().stream()
                .map(ReadBook::month)
                .distinct()
                .filter(month -> month.isBefore(currentMonth))
                .forEach(month -> settleMonth(log, month));
        log.years().stream()
                .filter(year -> year.isBefore(Year.from(currentMonth)))
                .forEach(year -> settleYear(log, year));
    }

    private void forgetAwardsOfBooksReadAnotherTime(ReadingLog log) {
        List<BookAward> awards = bookAwardRepository.all();
        awards.stream()
                .filter(award -> !awardedBookCheck.stillReadThen(award, log))
                .forEach(award -> bookAwardRepository.remove(award.period()));
    }

    public void chooseMonthBook(ChooseMonthBookCommand command) {
        ReadingLog log = readingLogReader.read();
        List<ReadBook> candidates = log.in(command.month());
        ReadBook chosen = chosenAmong(candidates, command.book());
        AwardPeriod period = new AwardPeriod(command.month());
        bookAwardRepository.save(new BookAward(period, awarded(chosen), AwardChoice.OWNER));
    }

    public void chooseYearBook(ChooseYearBookCommand command) {
        ReadingLog log = readingLogReader.read();
        List<ReadBook> candidates = log.in(command.year());
        ReadBook chosen = chosenAmong(candidates, command.book());
        AwardPeriod period = new AwardPeriod(command.year());
        bookAwardRepository.save(new BookAward(period, awarded(chosen), AwardChoice.OWNER));
    }

    private void settleMonth(ReadingLog log, YearMonth month) {
        AwardPeriod period = new AwardPeriod(month);
        if (bookAwardRepository.find(period).isPresent()) {
            return;
        }
        List<ReadBook> books = log.in(month);
        awardRanking
                .leader(books)
                .ifPresent(leader ->
                        bookAwardRepository.save(new BookAward(period, awarded(leader), AwardChoice.AUTOMATIC)));
    }

    private void settleYear(ReadingLog log, Year year) {
        AwardPeriod period = new AwardPeriod(year);
        if (bookAwardRepository.find(period).isPresent()) {
            return;
        }
        List<ReadBook> yearBooks = log.in(year);
        List<ReadBook> monthBooks = IntStream.rangeClosed(1, 12)
                .mapToObj(year::atMonth)
                .map(month -> bookAwardRepository.find(new AwardPeriod(month)))
                .flatMap(Optional::stream)
                .flatMap(award -> inLog(yearBooks, award.book().id()).stream())
                .toList();
        awardRanking
                .leader(monthBooks)
                .ifPresent(leader ->
                        bookAwardRepository.save(new BookAward(period, awarded(leader), AwardChoice.AUTOMATIC)));
    }

    private Optional<ReadBook> inLog(List<ReadBook> yearBooks, BookId book) {
        return yearBooks.stream()
                .filter(read -> read.book().id().equals(book))
                .findFirst();
    }

    private ReadBook chosenAmong(List<ReadBook> candidates, BookId book) {
        return candidates.stream()
                .filter(candidate -> candidate.book().id().equals(book))
                .findFirst()
                .orElseThrow(() -> new BookRuleViolationException("book.award.notReadThen"));
    }

    private AwardedBook awarded(ReadBook book) {
        return new AwardedBook(
                book.book().id(),
                book.book().title(),
                book.authors(),
                book.book().coverColor());
    }
}
