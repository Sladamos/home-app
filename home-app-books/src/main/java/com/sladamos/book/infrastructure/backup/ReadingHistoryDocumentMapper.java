package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.application.backup.ReadingHistory;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.statistics.AwardChoice;
import com.sladamos.book.domain.statistics.AwardPeriod;
import com.sladamos.book.domain.statistics.AwardedBook;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.ReadingChallenge;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import com.sladamos.book.infrastructure.backup.ReadingHistoryDocument.AwardDocument;
import com.sladamos.book.infrastructure.backup.ReadingHistoryDocument.ChallengeDocument;
import com.sladamos.book.infrastructure.backup.ReadingHistoryDocument.GenreFactorDocument;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ReadingHistoryDocumentMapper {

    public ReadingHistoryDocument toDocument(ReadingHistory history) {
        List<ChallengeDocument> challenges = history.challenges().stream()
                .map(challenge ->
                        new ChallengeDocument(challenge.year().getValue(), challenge.books(), challenge.pages()))
                .toList();
        List<AwardDocument> awards =
                history.awards().stream().map(this::toDocument).toList();
        List<GenreFactorDocument> genres = history.factors().entrySet().stream()
                .map(entry -> new GenreFactorDocument(
                        entry.getKey().value(), entry.getValue().value()))
                .toList();
        String pace = history.chosenPace().map(ReadingPace::name).orElse(null);
        return new ReadingHistoryDocument(challenges, awards, pace, genres);
    }

    public ReadingHistory toHistory(ReadingHistoryDocument document) {
        List<ReadingChallenge> challenges = document.challenges().stream()
                .map(challenge -> new ReadingChallenge(Year.of(challenge.year()), challenge.books(), challenge.pages()))
                .toList();
        List<BookAward> awards = document.awards().stream().map(this::toAward).toList();
        Map<Genre, ReadingFactor> factors = document.genres().stream()
                .collect(Collectors.toMap(
                        genre -> new Genre(genre.genre()),
                        genre -> new ReadingFactor(genre.factor()),
                        (first, second) -> second));
        ReadingPace pace = document.pace() == null ? null : ReadingPace.valueOf(document.pace());
        return new ReadingHistory(challenges, awards, pace, factors);
    }

    private AwardDocument toDocument(BookAward award) {
        return new AwardDocument(
                award.period().key(),
                award.book().id().value(),
                award.book().title().value(),
                award.book().authors(),
                award.book().coverColor().value(),
                award.choice().name());
    }

    private BookAward toAward(AwardDocument document) {
        AwardedBook book = new AwardedBook(
                new BookId(document.bookId()),
                new Title(document.title()),
                document.authors(),
                new CoverColor(document.coverColor()));
        return new BookAward(new AwardPeriod(document.period()), book, AwardChoice.valueOf(document.choice()));
    }
}
