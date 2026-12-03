package com.sladamos.book.application.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.text.WordKeys;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.Title;
import java.util.List;
import org.junit.jupiter.api.Test;

class IsbnCandidateRankingTest {

    private final IsbnCandidateRanking ranking = new IsbnCandidateRanking(new WordKeys());

    private final IsbnCandidatesQuery query =
            new IsbnCandidatesQuery(new Title("Więzień Labiryntu"), "James Dashner", "Papierowy Księżyc", 2014);

    @Test
    void shouldPutTheEditionOfTheSamePublisherAndYearFirst() {
        FoundIsbnCandidate otherPublisher = found("9788328707955", "Więzień labiryntu", "Wydawnictwo Rebis", 2014);
        FoundIsbnCandidate samePublisher =
                found("9788361386520", "Więzień labiryntu", "Wydawnictwo \"Papierowy Księżyc\"", 2014);
        FoundIsbnCandidate laterPrint = found("9788365521101", "Więzień labiryntu", "Papierowy Księżyc", 2018);

        List<IsbnCandidate> ranked = ranking.ranked(query, List.of(otherPublisher, laterPrint, samePublisher));

        assertThat(ranked)
                .extracting(IsbnCandidate::isbn)
                .containsExactly("9788361386520", "9788365521101", "9788328707955");
        assertThat(ranked.getFirst().samePublisher()).isTrue();
        assertThat(ranked.getFirst().sameYear()).isTrue();
        assertThat(ranked.getLast().samePublisher()).isFalse();
    }

    @Test
    void shouldNotLetAnotherBookOfTheSamePublisherAndYearPassTheRightTitle() {
        FoundIsbnCandidate otherBook = found("9788365830517", "Lek na śmierć", "Papierowy Księżyc", 2014);
        FoundIsbnCandidate earlierPrint = found("9788361386100", "Więzień labiryntu", "Papierowy Księżyc", 2011);

        List<IsbnCandidate> ranked = ranking.ranked(query, List.of(otherBook, earlierPrint));

        assertThat(ranked).extracting(IsbnCandidate::isbn).containsExactly("9788361386100", "9788365830517");
    }

    @Test
    void shouldPreferTheExactTitleWhenNothingElseIsKnown() {
        IsbnCandidatesQuery titleOnly = new IsbnCandidatesQuery(new Title("Hamlet"), null, null, null);
        FoundIsbnCandidate collection = found("9788308060179", "Hamlet. Makbet. Otello", null, 2016);
        FoundIsbnCandidate exact = found("9788375780598", "Hamlet", null, 2010);

        List<IsbnCandidate> ranked = ranking.ranked(titleOnly, List.of(collection, exact));

        assertThat(ranked).extracting(IsbnCandidate::isbn).containsExactly("9788375780598", "9788308060179");
    }

    private FoundIsbnCandidate found(String isbn, String title, String publisher, Integer year) {
        return new FoundIsbnCandidate(new Isbn(isbn), title, List.of("James Dashner"), publisher, year);
    }
}
