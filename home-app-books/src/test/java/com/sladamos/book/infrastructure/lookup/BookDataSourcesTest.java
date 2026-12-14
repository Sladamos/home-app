package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.api.LookupStubServer;
import com.sladamos.book.application.lookup.BookDataSource;
import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundGenre;
import com.sladamos.book.application.lookup.FoundSeries;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.Isbn;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class BookDataSourcesTest {

    private static final LookupStubServer STUB = new LookupStubServer();

    @Autowired
    private WikidataSource wikidataSource;

    @Autowired
    private EIsbnSource eIsbnSource;

    @Autowired
    private NationalLibrarySource nationalLibrarySource;

    @Autowired
    private OpenLibrarySource openLibrarySource;

    @DynamicPropertySource
    static void lookupSources(DynamicPropertyRegistry registry) {
        registry.add("books.lookup.national-library-url", () -> STUB.url("bn"));
        registry.add("books.lookup.e-isbn-url", () -> STUB.url("eisbn"));
        registry.add("books.lookup.wikidata-url", () -> STUB.url("wikidata"));
        registry.add("books.lookup.open-library-url", () -> STUB.url("openlibrary"));
        registry.add("books.lookup.gap-between-calls", () -> "0s");
        registry.add("books.lookup.timeout", () -> "3s");
    }

    private FoundEdition foundIn(BookDataSource bookDataSource, String isbn) {
        return bookDataSource.find(new Isbn(isbn)).orElseThrow();
    }

    @Test
    void shouldReadEveryFieldOfAWikidataEdition() {
        FoundEdition edition = foundIn(wikidataSource, "9788324142200");

        assertThat(edition.title()).isEqualTo("Niezgodna");
        assertThat(edition.authors()).containsExactly("Veronica Roth");
        assertThat(edition.publisher()).isEqualTo("Wydawnictwo Amber");
        assertThat(edition.publicationYear()).isEqualTo(2012);
        assertThat(edition.pageCount()).isEqualTo(352);
        assertThat(edition.language()).isEqualTo("pl");
        assertThat(edition.series()).isEqualTo(new FoundSeries("Niezgodna (cykl)", 1));
        assertThat(edition.genres())
                .containsExactly(new FoundGenre("dreszczowiec", true), new FoundGenre("fantastyka naukowa", true));
    }

    @Test
    void shouldSkipWikidataGenresWithoutAPolishName() {
        FoundEdition edition = foundIn(wikidataSource, "9788375780598");

        assertThat(edition.genres()).containsExactly(new FoundGenre("fantasy", true));
        assertThat(edition.series()).isEqualTo(new FoundSeries("Wiedźmin", 8));
    }

    @Test
    void shouldTakeTheBookTitleNotTheSeriesTitleFromEIsbn() {
        FoundEdition edition = foundIn(eIsbnSource, "9788394083267");

        assertThat(edition.title()).isEqualTo("Źródła do dziejów Żydów na Śląsku Cieszyńskim (1531-1848)");
        assertThat(edition.series()).isEqualTo(new FoundSeries("Bibliotheca Tessinensis", 10));
        assertThat(edition.language()).isEqualTo("pl");
        assertThat(edition.binding()).isEqualTo(Binding.HARDCOVER);
        assertThat(edition.publicationDate()).isEqualTo(LocalDate.of(2025, 4, 30));
        assertThat(edition.publicationYear()).isEqualTo(2025);
        assertThat(edition.authors()).isEmpty();
    }

    @Test
    void shouldReadPagesBindingAndImprintFromEIsbn() {
        FoundEdition edition = foundIn(eIsbnSource, "9788394077228");

        assertThat(edition.pageCount()).isEqualTo(356);
        assertThat(edition.binding()).isEqualTo(Binding.PAPERBACK);
        assertThat(edition.publisher()).isEqualTo("marketingmarki.pl");
        assertThat(edition.authors()).containsExactly("Ida M. Kozłowski");
    }

    @Test
    void shouldTakeCoauthorsButNotTranslatorsOrIllustratorsFromTheNationalLibrary() {
        FoundEdition goodOmens = foundIn(nationalLibrarySource, "9788381690867");
        FoundEdition gargantis = foundIn(nationalLibrarySource, "9788328075191");

        assertThat(goodOmens.authors()).containsExactly("Terry Pratchett", "Neil Gaiman");
        assertThat(gargantis.authors()).containsExactly("Thomas Taylor");
    }

    @Test
    void shouldReadTheBindingTheNationalLibraryWritesNextToTheIsbn() {
        assertThat(foundIn(nationalLibrarySource, "9788381690867").binding()).isEqualTo(Binding.PAPERBACK);
        assertThat(foundIn(nationalLibrarySource, "9788308060179").binding()).isEqualTo(Binding.HARDCOVER);
        assertThat(foundIn(nationalLibrarySource, "8308029779").binding()).isNull();
    }

    @Test
    void shouldTakeOnlyThePolishTitleAndAuthorFromATranslationThatQuotesTheOriginalIsbn() {
        FoundEdition krewElfow = foundIn(nationalLibrarySource, "9788375780659");

        assertThat(krewElfow.title()).isEqualTo("Krew elfów");
        assertThat(krewElfow.authors()).containsExactly("Andrzej Sapkowski");
        assertThat(krewElfow.language()).isEqualTo("pl");
        assertThat(krewElfow.publisher()).isNull();
        assertThat(krewElfow.publicationYear()).isNull();
        assertThat(krewElfow.series()).isNull();
    }

    @Test
    void shouldFindInTheNetworkOfLibrariesWhatTheNationalLibraryDoesNotHave() {
        FoundEdition easternKingdoms = foundIn(nationalLibrarySource, "9788366575578");
        FoundEdition voljin = foundIn(nationalLibrarySource, "9788366575981");

        assertThat(easternKingdoms.title()).isEqualTo("Podróż przez Azeroth");
        assertThat(easternKingdoms.authors()).containsExactly("Christie Golden");
        assertThat(easternKingdoms.publisher()).isEqualTo("Insignis Media");
        assertThat(easternKingdoms.publicationYear()).isEqualTo(2021);
        assertThat(easternKingdoms.pageCount()).isEqualTo(123);
        assertThat(easternKingdoms.language()).isEqualTo("pl");
        assertThat(easternKingdoms.genres())
                .containsExactly(new FoundGenre("Fantasy", true), new FoundGenre("Powieść", true));
        assertThat(voljin.title()).isEqualTo("Vol'Jin");
        assertThat(voljin.pageCount()).isEqualTo(330);
    }

    @Test
    void shouldFindNothingWhenNeitherCatalogueHasTheBook() {
        assertThat(nationalLibrarySource.find(new Isbn("9788328708051"))).isEmpty();
    }

    @Test
    void shouldSkipAnOpenLibraryTitleWithLostPolishLetters() {
        FoundEdition wiezaJaskolki = foundIn(openLibrarySource, "9788375780680");

        assertThat(wiezaJaskolki.title()).isNull();
        assertThat(wiezaJaskolki.authors()).containsExactly("Andrzej Sapkowski");
    }
}
