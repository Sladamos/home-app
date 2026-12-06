package com.sladamos.book.api;

import com.sladamos.book.api.request.PutBookAwardRequest;
import com.sladamos.book.api.request.PutReadingChallengeRequest;
import com.sladamos.book.api.request.PutReadingPaceRequest;
import com.sladamos.book.application.statistics.ChangeReadingPaceCommand;
import com.sladamos.book.application.statistics.ChooseMonthBookCommand;
import com.sladamos.book.application.statistics.ChooseYearBookCommand;
import com.sladamos.book.application.statistics.ReadingStatisticsQuery;
import com.sladamos.book.application.statistics.SetReadingChallengeCommand;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.statistics.ReadingChallenge;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StatisticsRequestMapper {

    private static final int FIRST_YEAR = 1000;

    private static final int LAST_YEAR = 9999;

    public ReadingStatisticsQuery statisticsQuery(Integer year) {
        Optional<Year> chosenYear = Optional.ofNullable(year).map(this::yearOf);
        return new ReadingStatisticsQuery(chosenYear);
    }

    public SetReadingChallengeCommand setReadingChallengeCommand(int year, PutReadingChallengeRequest request) {
        if (request.books() == null) {
            throw new InvalidValueException("book.validation.challenge");
        }
        ReadingChallenge challenge = new ReadingChallenge(yearOf(year), request.books(), request.pages());
        return new SetReadingChallengeCommand(challenge);
    }

    public ChooseMonthBookCommand chooseMonthBookCommand(String month, PutBookAwardRequest request) {
        try {
            YearMonth chosenMonth = YearMonth.parse(month);
            return new ChooseMonthBookCommand(chosenMonth, bookOf(request));
        } catch (DateTimeParseException exception) {
            throw new InvalidValueException("book.validation.awardPeriod");
        }
    }

    public ChooseYearBookCommand chooseYearBookCommand(int year, PutBookAwardRequest request) {
        return new ChooseYearBookCommand(yearOf(year), bookOf(request));
    }

    public ChangeReadingPaceCommand changeReadingPaceCommand(PutReadingPaceRequest request) {
        return new ChangeReadingPaceCommand(paceOf(request.pace()));
    }

    private ReadingPace paceOf(String pace) {
        return Arrays.stream(ReadingPace.values())
                .filter(candidate -> candidate.name().equals(pace))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("book.validation.readingPace"));
    }

    private Year yearOf(int year) {
        if (year < FIRST_YEAR || year > LAST_YEAR) {
            throw new InvalidValueException("book.validation.year");
        }
        return Year.of(year);
    }

    private BookId bookOf(PutBookAwardRequest request) {
        return new BookId(request.bookId());
    }
}
