package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SeriesControllerTest {

    private static final String WITCHER = "{\"name\":\" Wiedźmin \",\"mainGenres\":[\"Fantasy\"]}";

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private String seriesPath(UUID id) {
        return "/api/books/series/" + id;
    }

    private UUID addWitcher() throws Exception {
        UUID id = UUID.randomUUID();
        bookApiClient.putJson(seriesPath(id), WITCHER).andExpect(status().isCreated());
        return id;
    }

    private UUID addBookInSeries(String title, UUID series, String placement) throws Exception {
        return bookApiClient.addBook("{\"title\":\"" + title + "\",\"authors\":[\"Andrzej Sapkowski\"],"
                + "\"details\":{\"genres\":[\"Fantasy\",\"Klasyka\"],\"series\":{\"id\":\"" + series + "\"," + placement
                + "}}}");
    }

    private ResultActions patchJson(String path, String json) throws Exception {
        return mockMvc.perform(
                patch(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void shouldCreateSeriesOnceAndListItWithItsBooks() throws Exception {
        UUID id = addWitcher();
        addBookInSeries("Ostatnie życzenie", id, "\"slot\":\"PART\",\"part\":1");

        bookApiClient.putJson(seriesPath(id), WITCHER).andExpect(status().isOk());
        mockMvc.perform(get("/api/books/series"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].name").value("Wiedźmin"))
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].mainGenres[0]").value("Fantasy"))
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].books").value(1));
    }

    @Test
    void shouldShowPlacementInBookViewAndListSeriesInReadingOrder() throws Exception {
        UUID series = addWitcher();
        UUID second = addBookInSeries(
                "Krew elfów",
                series,
                "\"slot\":\"PART\",\"part\":2},\"edition\":{\"volumeNumber\":1,\"volumeCount\":2");
        addBookInSeries("Ostatnie życzenie", series, "\"slot\":\"PART\",\"part\":1");
        addBookInSeries("Sezon burz", series, "\"slot\":\"EXTRA_BEFORE_FIRST\"");

        bookApiClient
                .book(second)
                .andExpect(jsonPath("$.details.series.id").value(series.toString()))
                .andExpect(jsonPath("$.details.series.name").value("Wiedźmin"))
                .andExpect(jsonPath("$.details.series.slot").value("PART"))
                .andExpect(jsonPath("$.details.series.part").value(2))
                .andExpect(jsonPath("$.details.edition.volumeNumber").value(1))
                .andExpect(jsonPath("$.details.edition.volumeCount").value(2));
        mockMvc.perform(get("/api/books?sort=TITLE&series=" + series))
                .andExpect(jsonPath("$.totalBooks").value(3))
                .andExpect(jsonPath("$.entries[0].book.title").value("Sezon burz"))
                .andExpect(jsonPath("$.entries[1].book.title").value("Ostatnie życzenie"))
                .andExpect(jsonPath("$.entries[2].book.title").value("Krew elfów"));
        mockMvc.perform(get("/api/books?size=100"))
                .andExpect(jsonPath("$.entries[?(@.series.id == '" + series + "')].series.books")
                        .value(3))
                .andExpect(jsonPath("$.entries[?(@.series.id == '" + series + "')].series.firstBooks[0].title")
                        .value("Sezon burz"));
        mockMvc.perform(get("/api/books?size=100&search=Krew"))
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].series.id").value(series.toString()))
                .andExpect(jsonPath("$.entries[0].series.books").value(3));
    }

    @Test
    void shouldRenameSeriesAndSwapItsGenresInBooks() throws Exception {
        UUID series = addWitcher();
        UUID book = addBookInSeries("Ostatnie życzenie", series, "\"slot\":\"UNNUMBERED\"");

        patchJson(seriesPath(series), "{\"name\":\"Saga o wiedźminie\",\"mainGenres\":[\"Dark fantasy\"]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Saga o wiedźminie"));

        bookApiClient
                .book(book)
                .andExpect(jsonPath("$.details.series.name").value("Saga o wiedźminie"))
                .andExpect(jsonPath("$.details.genres[0]").value("Dark fantasy"))
                .andExpect(jsonPath("$.details.genres[1]").value("Klasyka"))
                .andExpect(jsonPath("$.details.genres.length()").value(2));
    }

    @Test
    void shouldSaveGenresAndTheOrderOfPartsTogetherIdempotently() throws Exception {
        UUID series = addWitcher();
        UUID first = addBookInSeries("Ostatnie życzenie", series, "\"slot\":\"PART\",\"part\":1");
        UUID second = addBookInSeries("Miecz przeznaczenia", series, "\"slot\":\"PART\",\"part\":2");
        String change = "{\"mainGenres\":[\"Dark fantasy\"],\"parts\":[[\"" + second + "\"],[\"" + first + "\"]]}";

        patchJson(seriesPath(series), change).andExpect(status().isOk());
        patchJson(seriesPath(series), change).andExpect(status().isOk());

        bookApiClient
                .book(second)
                .andExpect(jsonPath("$.details.series.part").value(1))
                .andExpect(jsonPath("$.details.genres[0]").value("Dark fantasy"));
        bookApiClient.book(first).andExpect(jsonPath("$.details.series.part").value(2));
        patchJson(seriesPath(series), "{\"parts\":[[\"" + first + "\"]]}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.series.order"));
    }

    @Test
    void shouldExplainWrongSeriesRequests() throws Exception {
        UUID missing = UUID.randomUUID();
        addWitcher();

        mockMvc.perform(get(seriesPath(missing)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("book.series.notFound"));
        bookApiClient
                .putJson(seriesPath(UUID.randomUUID()), "{\"name\":\"WIEDŹMIN\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.series.nameTaken"));
        bookApiClient
                .putJson(seriesPath(UUID.randomUUID()), "{\"name\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.seriesName"));
        bookApiClient
                .putJson(
                        "/api/books/" + UUID.randomUUID(),
                        "{\"title\":\"X\",\"authors\":[\"Y\"],\"details\":{\"series\":{\"id\":\"" + missing
                                + "\",\"slot\":\"UNNUMBERED\"}}}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.series.unknown"));
        bookApiClient
                .putJson(
                        "/api/books/" + UUID.randomUUID(),
                        "{\"title\":\"X\",\"authors\":[\"Y\"],\"details\":{\"series\":{\"id\":\"" + missing
                                + "\",\"slot\":\"PART\"}}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.seriesPosition"));
    }
}
