package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReadingStatisticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private BookApiClient bookApiClient;

    @BeforeEach
    void createClient() {
        bookApiClient = new BookApiClient(mockMvc);
    }

    private UUID finishedBook(String title, int rating, String finishedOn) throws Exception {
        return bookApiClient.addBook(
                """
                {"title":"%s","authors":["Stanisław Lem"],
                 "details":{"genres":["Fantastyka"],"rating":%d,"edition":{"pageCount":200}},
                 "reading":{"status":"FINISHED","finishedOn":"%s"}}
                """
                        .formatted(title, rating, finishedOn));
    }

    @Test
    void shouldSummariseTheChosenYear() throws Exception {
        finishedBook("Solaris", 5, "2025-03-10");
        finishedBook("Eden", 3, "2025-03-20");
        bookApiClient
                .putJson("/api/books/statistics/challenges/2025", "{\"books\":12,\"pages\":5000}")
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/statistics").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2025))
                .andExpect(jsonPath("$.totals.books").value(2))
                .andExpect(jsonPath("$.totals.pages").value(400))
                .andExpect(jsonPath("$.totals.minutes").value(600))
                .andExpect(jsonPath("$.timeline[2].books").value(2))
                .andExpect(jsonPath("$.genres[0].genre").value("Fantastyka"))
                .andExpect(jsonPath("$.challenge.goalBooks").value(12))
                .andExpect(jsonPath("$.challenge.goalPages").value(5000))
                .andExpect(jsonPath("$.awards.months[2].award.title").value("Solaris"));
    }

    @Test
    void shouldSummariseAllYears() throws Exception {
        finishedBook("Solaris", 5, "2024-03-10");

        mockMvc.perform(get("/api/books/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").isEmpty())
                .andExpect(jsonPath("$.timeline[0].period").value(2024))
                .andExpect(jsonPath("$.timeline[0].books").value(1));
    }

    @Test
    void shouldSaveBookOfTheMonthChosenByTheOwner() throws Exception {
        finishedBook("Solaris", 5, "2025-03-10");
        UUID eden = finishedBook("Eden", 3, "2025-03-20");

        bookApiClient
                .putJson("/api/books/statistics/awards/months/2025-03", "{\"bookId\":\"" + eden + "\"}")
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/statistics").param("year", "2025"))
                .andExpect(jsonPath("$.awards.months[2].award.title").value("Eden"))
                .andExpect(jsonPath("$.awards.months[2].award.saved").value(true))
                .andExpect(jsonPath("$.awards.months[2].award.chosenByOwner").value(true));
    }

    @Test
    void shouldSaveBookOfTheYearChosenByTheOwner() throws Exception {
        UUID eden = finishedBook("Eden", 3, "2025-03-20");

        bookApiClient
                .putJson("/api/books/statistics/awards/years/2025", "{\"bookId\":\"" + eden + "\"}")
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/statistics").param("year", "2025"))
                .andExpect(jsonPath("$.awards.bookOfYear.title").value("Eden"));
    }

    @Test
    void shouldRefuseAwardForBookNotReadThen() throws Exception {
        UUID eden = finishedBook("Eden", 3, "2025-03-20");

        bookApiClient
                .putJson("/api/books/statistics/awards/months/2025-04", "{\"bookId\":\"" + eden + "\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("book.award.notReadThen"));
    }

    @Test
    void shouldRefuseUnreadableMonth() throws Exception {
        bookApiClient
                .putJson("/api/books/statistics/awards/months/marzec", "{\"bookId\":\"" + UUID.randomUUID() + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.awardPeriod"));
    }

    @Test
    void shouldRefuseChallengeWithoutBooks() throws Exception {
        bookApiClient
                .putJson("/api/books/statistics/challenges/2026", "{\"books\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.challenge"));
    }

    @Test
    void shouldChangeReadingPaceAndGenreFactor() throws Exception {
        finishedBook("Solaris", 5, "2025-03-10");
        String genres = mockMvc.perform(get("/api/books/genres"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<String> genreIds = JsonPath.read(genres, "$[?(@.name == 'Fantastyka')].id");

        bookApiClient
                .putJson("/api/books/statistics/reading-pace", "{\"pace\":\"FAST\"}")
                .andExpect(status().isNoContent());
        bookApiClient
                .putJson("/api/books/genres/" + genreIds.getFirst() + "/reading-factor", "{\"factor\":2}")
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books/genres"))
                .andExpect(
                        jsonPath("$[?(@.name == 'Fantastyka')].readingFactor").value(2.0))
                .andExpect(jsonPath("$[?(@.name == 'Fantastyka')].defaultReadingFactor")
                        .value(1.0));
        mockMvc.perform(get("/api/books/statistics").param("year", "2025"))
                .andExpect(jsonPath("$.pace").value("FAST"))
                .andExpect(jsonPath("$.totals.minutes").value(400));
    }

    @Test
    void shouldRefuseUnknownPace() throws Exception {
        bookApiClient
                .putJson("/api/books/statistics/reading-pace", "{\"pace\":\"TURBO\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.readingPace"));
    }

    @Test
    void shouldRefuseFactorOutsideRange() throws Exception {
        bookApiClient
                .putJson("/api/books/genres/" + UUID.randomUUID() + "/reading-factor", "{\"factor\":9}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("book.validation.readingFactor"));
    }
}
