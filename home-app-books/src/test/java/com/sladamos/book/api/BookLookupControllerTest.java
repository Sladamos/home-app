package com.sladamos.book.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BookLookupControllerTest {

    private static final LookupStubServer STUB = new LookupStubServer();

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void lookupSources(DynamicPropertyRegistry registry) {
        registry.add("books.lookup.national-library-url", () -> STUB.url("bn"));
        registry.add("books.lookup.library-of-congress-url", () -> STUB.url("loc"));
        registry.add("books.lookup.e-isbn-url", () -> STUB.url("eisbn"));
        registry.add("books.lookup.open-library-url", () -> STUB.url("openlibrary"));
        registry.add("books.lookup.open-library-covers-url", () -> STUB.url("covers"));
        registry.add("books.lookup.wikidata-url", () -> STUB.url("wikidata"));
        registry.add("books.lookup.internet-archive-url", () -> STUB.url("ia"));
        registry.add("books.lookup.gap-between-calls", () -> "0s");
        registry.add("books.lookup.timeout", () -> "3s");
    }

    @Test
    void shouldProposeAPolishEditionFromTheSourcesThatKnowIt() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/978-83-7578-059-8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[?(@.source == 'NATIONAL_LIBRARY')].status")
                        .value("FOUND"))
                .andExpect(jsonPath("$.sources[?(@.source == 'E_ISBN')].status").value("NOT_FOUND"))
                .andExpect(
                        jsonPath("$.sources[?(@.source == 'WIKIDATA')].status").value("FOUND"))
                .andExpect(jsonPath("$.sources[?(@.source == 'OPEN_LIBRARY')].status")
                        .value("FOUND"))
                .andExpect(jsonPath("$.proposal.titles").value(contains("Sezon burz")))
                .andExpect(jsonPath("$.proposal.authors").value(contains("Andrzej Sapkowski")))
                .andExpect(jsonPath("$.proposal.publishers").value(contains("SuperNowa")))
                .andExpect(jsonPath("$.proposal.publicationYears").value(contains(2013)))
                .andExpect(jsonPath("$.proposal.pageCounts").value(contains(404)))
                .andExpect(jsonPath("$.sources[?(@.source == 'LIBRARY_OF_CONGRESS')].status")
                        .value("NOT_FOUND"))
                .andExpect(jsonPath("$.proposal.language").value("pl"))
                .andExpect(jsonPath("$.proposal.series.name").value("Wiedźmin"))
                .andExpect(jsonPath("$.proposal.series.part").value(8))
                .andExpect(jsonPath("$.proposal.genres").value(contains("Fantasy")))
                .andExpect(jsonPath("$.proposal.covers[*].key").value(contains("library")));
    }

    @Test
    void shouldTakeBindingDateAndImprintFromEIsbn() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9788378649236"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles[0]").value("Czego pragniesz Ty, Jezu..."))
                .andExpect(jsonPath("$.proposal.authors").value(contains("Francisco Fernández-Carvajal")))
                .andExpect(jsonPath("$.proposal.publishers[0]").value("Wydawnictwo AA"))
                .andExpect(jsonPath("$.proposal.publicationDate").value("2023-02-10"))
                .andExpect(jsonPath("$.proposal.pageCounts").value(contains(211)))
                .andExpect(jsonPath("$.proposal.binding").value("PAPERBACK"))
                .andExpect(jsonPath("$.proposal.covers").value(empty()));
    }

    @Test
    void shouldReportASourceThatDoesNotAnswerAndKeepTheOthers() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/" + LookupStubServer.FAILING_ISBN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[?(@.source == 'NATIONAL_LIBRARY')].status")
                        .value("FAILED"))
                .andExpect(jsonPath("$.sources[?(@.source == 'OPEN_LIBRARY')].status")
                        .value("NOT_FOUND"))
                .andExpect(jsonPath("$.proposal.titles").value(empty()));
    }

    @Test
    void shouldServeTheCoverFoundOnTheInternet() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9788375780598/covers/library"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mockMvc.perform(get("/api/books/isbn-lookups/9788378649236/covers/library"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/isbn-lookups/9788375780598/covers/other-x"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldOfferThePublisherCoverAndCoversOfOtherEditionsWithPlainDescription() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9788311161467"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles").value(contains("Folwark zwierzęcy")))
                .andExpect(jsonPath("$.proposal.description").value(startsWith("Odrzucana przez")))
                .andExpect(jsonPath("$.proposal.covers[*].key")
                        .value(contains(
                                "publisher",
                                "other-ol-13964639",
                                "other-ol-13964622",
                                "other-ol-12106581",
                                "other-ol-13315281")))
                .andExpect(jsonPath("$.proposal.covers[0].otherEdition").value(false))
                .andExpect(jsonPath("$.proposal.covers[1].otherEdition").value(true));
        mockMvc.perform(get("/api/books/isbn-lookups/9788311161467/covers/publisher"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/books/isbn-lookups/9788311161467/covers/other-ol-13964639"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRefuseAnInvalidIsbn() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9788375780599")).andExpect(status().isBadRequest());
    }

    @Test
    void shouldDescribeAnEnglishBookFromTheLibraryOfCongressInPolishGenres() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9780062671189"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[?(@.source == 'LIBRARY_OF_CONGRESS')].status")
                        .value("FOUND"))
                .andExpect(jsonPath("$.proposal.titles").value(contains("The Night Watchman")))
                .andExpect(jsonPath("$.proposal.authors").value(contains("Louise Erdrich")))
                .andExpect(jsonPath("$.proposal.publishers[0]").value("Harper, an imprint of HarperCollinsPublishers"))
                .andExpect(jsonPath("$.proposal.publicationYears").value(contains(2020)))
                .andExpect(jsonPath("$.proposal.pageCounts").value(contains(451)))
                .andExpect(jsonPath("$.proposal.language").value("en"))
                .andExpect(jsonPath("$.proposal.binding").value("HARDCOVER"))
                .andExpect(jsonPath("$.proposal.genres").value(contains("Historyczna")))
                .andExpect(jsonPath("$.proposal.description").value(startsWith("Based on the extraordinary life")));
    }

    @Test
    void shouldTakeTheLanguageOfAnEditionOnlyOpenLibraryKnows() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9780140449136"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles").value(contains("Crime and punishment")))
                .andExpect(jsonPath("$.proposal.language").value("en"))
                .andExpect(jsonPath("$.proposal.genres").value(hasItem("Psychologiczna")));
    }

    @Test
    void shouldSeparateTheVolumeFromTheTitleAndOfferCoversFromTheInternetArchive() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/978-83-08-06017-9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles").value(contains("Potop")))
                .andExpect(jsonPath("$.proposal.volume").value(1))
                .andExpect(jsonPath("$.proposal.series.name").value("Wielka kolekcja"))
                .andExpect(jsonPath("$.proposal.series.part").value(3))
                .andExpect(jsonPath("$.proposal.covers[*].key")
                        .value(contains(
                                "other-ia-potop0000sien",
                                "other-ia-bwb_P8-BGU-123",
                                "other-ia-potop0002henr",
                                "other-ia-potop0003henr")));
        mockMvc.perform(get("/api/books/isbn-lookups/9788308060179/covers/other-ia-potop0000sien"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/books/isbn-lookups/9788308060179/covers/other-ia-..%2F..%2Fetc"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldTakeTheVolumeOutOfATitleOpenLibraryWritesWithIt() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9788374802291"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles").value(contains("Dziedzictwo")))
                .andExpect(jsonPath("$.proposal.volume").value(2));
    }

    @Test
    void shouldReadTheSeriesPartWrittenInWordsAndKeepTheTitleApartFromTheSeries() throws Exception {
        mockMvc.perform(put("/api/books/series/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dziedzictwo\",\"mainGenres\":[\"Fantasy\"]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/books/isbn-lookups/9788374801102"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles").value(contains("Brisingr")))
                .andExpect(jsonPath("$.proposal.series.name").value("Dziedzictwo"))
                .andExpect(jsonPath("$.proposal.series.part").value(3));
    }

    @Test
    void shouldTakeTheSeriesOutOfATitleWhenAnotherSourceKnowsTheTitleAlone() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/9788328075191"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.titles").value(contains("Gargantis")))
                .andExpect(jsonPath("$.proposal.series.name").value("Malamander"))
                .andExpect(jsonPath("$.proposal.series.part").value(2))
                .andExpect(jsonPath("$.proposal.volume").doesNotExist());
    }

    @Test
    void shouldWritePublishersWithoutQuotesAndShortcuts() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups/8373895191"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.publishers").value(contains("Zielona Sowa")));
        mockMvc.perform(get("/api/books/isbn-lookups/8308029779"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.publishers").value(contains("Wydawnictwo Literackie")));
    }

    @Test
    void shouldFetchAPicturePastedAsALinkAndRefuseOtherAddresses() throws Exception {
        mockMvc.perform(get("/api/books/linked-covers").param("link", STUB.url("elibri") + "/cover.jpg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mockMvc.perform(get("/api/books/linked-covers").param("link", "file:///etc/passwd"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/books/linked-covers").param("link", "nie link"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldOfferEditionsOfTheSamePublisherAndYearFirst() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups")
                        .param("title", "Zostań, jeśli kochasz")
                        .param("author", "Gayle Forman")
                        .param("publisher", "Nasza Księgarnia")
                        .param("year", "2014"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[?(@.source == 'NATIONAL_LIBRARY')].status")
                        .value("FOUND"))
                .andExpect(jsonPath("$.sources[?(@.source == 'OPEN_LIBRARY')].status")
                        .value("FOUND"))
                .andExpect(jsonPath("$.candidates.length()").value(2))
                .andExpect(jsonPath("$.candidates[0].isbn").value("9788310127907"))
                .andExpect(jsonPath("$.candidates[0].samePublisher").value(true))
                .andExpect(jsonPath("$.candidates[0].sameYear").value(true))
                .andExpect(jsonPath("$.candidates[1].isbn").value("9788310135728"))
                .andExpect(jsonPath("$.candidates[1].sameYear").value(false));
    }

    @Test
    void shouldRefuseToSearchWithoutATitle() throws Exception {
        mockMvc.perform(get("/api/books/isbn-lookups").param("author", "Gayle Forman"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.title"));
    }
}
