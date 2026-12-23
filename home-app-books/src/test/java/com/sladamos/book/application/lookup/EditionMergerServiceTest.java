package com.sladamos.book.application.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.infrastructure.lookup.FileGenreDictionary;
import java.util.List;
import org.junit.jupiter.api.Test;

class EditionMergerServiceTest {

    private final GenreTranslationService genreTranslationService =
            new GenreTranslationService(new FileGenreDictionary());

    private final EditionMergerService editionMergerService = new EditionMergerService(
            genreTranslationService, new KnownSeriesNamesService(new InMemorySeriesRepository()));

    @Test
    void shouldTranslateGenresSkipFormsAndDropUnknownEnglishSubjects() {
        List<String> genres = genreTranslationService.translate(List.of(
                new FoundGenre("Powieść", true),
                new FoundGenre("Detective and mystery stories", false),
                new FoundGenre("Fantasy fiction", false),
                new FoundGenre("Dragons & Mythical Creatures", false),
                new FoundGenre("fantasy", true),
                new FoundGenre("Literatura młodzieżowa.", true),
                new FoundGenre("powieść epistolarna", true)));

        assertThat(genres).containsExactly("Kryminał", "Fantasy", "Młodzieżowa", "Epistolarna");
    }

    @Test
    void shouldKeepAnUnknownPolishGenreWithACapitalLetter() {
        List<String> genres = genreTranslationService.translate(List.of(new FoundGenre("realizm magiczny", true)));

        assertThat(genres).containsExactly("Realizm magiczny");
    }

    @Test
    void shouldPreferTheFirstSourceAndKeepDifferentAnswersAsAlternatives() {
        FoundEdition library = new FoundEditionBuilder()
                .title("Sezon burz")
                .publicationYear(2013)
                .series(new FoundSeries("Wiedźmin", null))
                .build();
        FoundEdition openLibrary = new FoundEditionBuilder()
                .title("Sezon Burz")
                .publicationYear(2014)
                .series(new FoundSeries("wiedźmin", 8))
                .build();

        EditionProposal proposal = editionMergerService.merge(
                List.of(
                        new SourceEdition(LookupSource.OPEN_LIBRARY, openLibrary),
                        new SourceEdition(LookupSource.NATIONAL_LIBRARY, library)),
                List.of());

        assertThat(proposal.titles()).containsExactly("Sezon burz");
        assertThat(proposal.publicationYears()).containsExactly(2013, 2014);
        assertThat(proposal.series()).isEqualTo(new FoundSeries("Wiedźmin", 8));
    }

    @Test
    void shouldShortenALongDescriptionToTheLimit() {
        String sentence = "Geralt wyrusza na kolejne zlecenie, a po drodze spotyka dawnych znajomych. ";
        FoundEdition edition =
                new FoundEditionBuilder().description(sentence.repeat(6)).build();

        EditionProposal proposal =
                editionMergerService.merge(List.of(new SourceEdition(LookupSource.E_ISBN, edition)), List.of());

        assertThat(proposal.description()).hasSizeLessThanOrEqualTo(300).endsWith("znajomych.");
    }

    @Test
    void shouldTurnAnHtmlDescriptionIntoPlainText() {
        FoundEdition edition = new FoundEditionBuilder()
                .description("<p>Bajka &quot;Folwark&quot; &amp; jej czasy.</p>  <p></p>")
                .build();

        EditionProposal proposal =
                editionMergerService.merge(List.of(new SourceEdition(LookupSource.E_ISBN, edition)), List.of());

        assertThat(proposal.description()).isEqualTo("Bajka \"Folwark\" & jej czasy.");
    }
}
