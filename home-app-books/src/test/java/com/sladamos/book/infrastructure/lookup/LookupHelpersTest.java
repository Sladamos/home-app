package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.details.Isbn;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class LookupHelpersTest {

    private final PersonNames personNames = new PersonNames();

    private final IsbnForms isbnForms = new IsbnForms();

    private final LanguageCodes languageCodes = new LanguageCodes();

    @Test
    void shouldTurnACatalogueNameIntoTheUsualOrder() {
        assertThat(personNames.natural("Sapkowski, Andrzej")).isEqualTo("Andrzej Sapkowski");
        assertThat(personNames.natural("Sapkowski, Andrzej (1948- ).")).isEqualTo("Andrzej Sapkowski");
        assertThat(personNames.natural("Fernández-Carvajal, Francisco")).isEqualTo("Francisco Fernández-Carvajal");
        assertThat(personNames.natural("J.R.R. Tolkien")).isEqualTo("J.R.R. Tolkien");
        assertThat(personNames.natural("Tolkien, J. R. R.")).isEqualTo("J. R. R. Tolkien");
        assertThat(personNames.natural("Prus, Bolesław.")).isEqualTo("Bolesław Prus");
    }

    @Test
    void shouldOfferEveryHyphenationOfBothIsbnForms() {
        assertThat(isbnForms.hyphenatedForms(new Isbn("9788375780598")))
                .contains("978-83-7578-059-8", "83-7578-059-6")
                .doesNotContain("9788375780598");
        assertThat(isbnForms.hyphenatedForms(new Isbn("0306406152"))).contains("0-306-40615-2", "978-0-306-40615-7");
    }

    @Test
    void shouldReadLibraryLanguageCodes() {
        assertThat(languageCodes.twoLetterCodeOf("pol")).contains("pl");
        assertThat(languageCodes.twoLetterCodeOf("ger")).contains("de");
        assertThat(languageCodes.twoLetterCodeOf("deu")).contains("de");
        assertThat(languageCodes.twoLetterCodeOf("EN")).contains("en");
        assertThat(languageCodes.twoLetterCodeOf("xyz")).isEmpty();
    }

    @Test
    void shouldCapitaliseAnEnglishCatalogueTitle() {
        EnglishTitles englishTitles = new EnglishTitles();

        assertThat(englishTitles.titleCased("The night watchman")).isEqualTo("The Night Watchman");
        assertThat(englishTitles.titleCased("A tale of two cities")).isEqualTo("A Tale of Two Cities");
        assertThat(englishTitles.titleCased("iPhone for the rest of us")).isEqualTo("iPhone for the Rest of Us");
    }

    @Test
    void shouldNotFetchAPastedLinkThatPointsIntoTheLocalNetwork() {
        LookupProperties lookupProperties =
                new LookupProperties("", "", "", "", "", "", "", Duration.ofSeconds(1), Duration.ZERO, false);
        LookupHttpClient lookupHttpClient =
                new LookupHttpClient(lookupProperties, Clock.systemUTC(), new HostRestPeriods(Clock.systemUTC()));
        PublisherCovers publisherCovers = new PublisherCovers(lookupHttpClient, lookupProperties);

        assertThat(publisherCovers.download("http://127.0.0.1:8080/api/books")).isEmpty();
        assertThat(publisherCovers.download("http://192.168.0.1/admin.jpg")).isEmpty();
        assertThat(publisherCovers.download("http://localhost/cover.jpg")).isEmpty();
        assertThat(publisherCovers.download("http://[fd12:3456::1]/cover.jpg")).isEmpty();
    }
}
