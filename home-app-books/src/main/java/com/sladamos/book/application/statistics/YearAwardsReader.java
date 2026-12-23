package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.statistics.AwardChoice;
import com.sladamos.book.domain.statistics.AwardPeriod;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.BookAwardRepository;
import java.time.Clock;
import java.time.Year;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

@Component
public class YearAwardsReader {

    private final BookAwardRepository bookAwardRepository;

    private final BookRepository bookRepository;

    private final AwardRanking awardRanking;

    private final AwardedBookCheck awardedBookCheck;

    private final Clock clock;

    public YearAwardsReader(
            BookAwardRepository bookAwardRepository,
            BookRepository bookRepository,
            AwardRanking awardRanking,
            AwardedBookCheck awardedBookCheck,
            Clock clock) {
        this.bookAwardRepository = bookAwardRepository;
        this.bookRepository = bookRepository;
        this.awardRanking = awardRanking;
        this.awardedBookCheck = awardedBookCheck;
        this.clock = clock;
    }

    public YearAwardsView view(ReadingLog log, Year year) {
        YearMonth currentMonth = YearMonth.now(clock);
        List<MonthAwardsView> months = IntStream.rangeClosed(1, 12)
                .mapToObj(year::atMonth)
                .map(month -> monthView(log, new AwardMonth(month, currentMonth)))
                .toList();
        Optional<BookAward> saved = savedAward(log, new AwardPeriod(year));
        if (saved.isPresent()) {
            return new YearAwardsView(year.getValue(), months, savedView(saved.get()), false);
        }
        List<ReadBook> yearBooks = log.in(year);
        List<ReadBook> monthBooks = months.stream()
                .map(MonthAwardsView::award)
                .flatMap(award -> Optional.ofNullable(award).stream())
                .flatMap(award -> inLog(yearBooks, award.bookId()).stream())
                .toList();
        AwardView leader =
                awardRanking.leader(monthBooks).map(this::provisionalView).orElse(null);
        boolean tie = leader == null && !monthBooks.isEmpty();
        return new YearAwardsView(year.getValue(), months, leader, tie);
    }

    private MonthAwardsView monthView(ReadingLog log, AwardMonth awardMonth) {
        YearMonth month = awardMonth.month();
        List<ReadBook> books = awardRanking.ranked(log.in(month));
        List<ReadBookView> views = books.stream().map(ReadBook::view).toList();
        boolean ended = month.isBefore(awardMonth.currentMonth());
        Optional<BookAward> saved = savedAward(log, new AwardPeriod(month));
        if (saved.isPresent()) {
            return new MonthAwardsView(month.getMonthValue(), views, savedView(saved.get()), false, ended);
        }
        AwardView leader = awardRanking.leader(books).map(this::provisionalView).orElse(null);
        boolean tie = leader == null && !books.isEmpty();
        return new MonthAwardsView(month.getMonthValue(), views, leader, tie, ended);
    }

    private Optional<BookAward> savedAward(ReadingLog log, AwardPeriod period) {
        Optional<BookAward> saved = bookAwardRepository.find(period);
        return saved.filter(award -> awardedBookCheck.stillReadThen(award, log));
    }

    private Optional<ReadBook> inLog(List<ReadBook> yearBooks, UUID bookId) {
        return yearBooks.stream()
                .filter(book -> book.book().id().value().equals(bookId))
                .findFirst();
    }

    private AwardView savedView(BookAward award) {
        Optional<Book> book = bookRepository.findById(award.book().id());
        UUID coverId = book.flatMap(Book::cover).map(CoverId::value).orElse(null);
        Optional<Volume> volume = book.map(Book::edition).map(Edition::volume);
        return new AwardView(
                award.book().id().value(),
                award.book().title().value(),
                award.book().authors(),
                coverId,
                award.book().coverColor().value(),
                true,
                award.choice() == AwardChoice.OWNER,
                volume.map(Volume::number).orElse(null),
                volume.map(Volume::count).orElse(null));
    }

    private AwardView provisionalView(ReadBook book) {
        ReadBookView view = book.view();
        return new AwardView(
                view.id(),
                view.title(),
                view.authors(),
                view.coverId(),
                view.coverColor(),
                false,
                false,
                view.volumeNumber(),
                view.volumeCount());
    }

    private record AwardMonth(YearMonth month, YearMonth currentMonth) {}
}
