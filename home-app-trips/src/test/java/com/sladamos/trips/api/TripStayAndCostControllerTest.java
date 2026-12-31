package com.sladamos.trips.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.trips.TripsTestDatabase;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class TripStayAndCostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TripsApiClient api;

    private String wroclaw;

    @BeforeEach
    void startWithOneTrip() throws Exception {
        new TripsTestDatabase(jdbcTemplate).empty();
        api = new TripsApiClient(mockMvc);
        wroclaw = api.addTrip("Wrocław", "2099-02-13", "2099-02-15");
    }

    @Test
    void addsAStayAndChangesOnlyTheSentParts() throws Exception {
        String id = UUID.randomUUID().toString();
        String apartment = "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Apartament Stare Miasto\","
                + "\"startsOn\":\"2099-02-13\",\"endsOn\":\"2099-02-15\",\"checkIn\":\"15:00\","
                + "\"priceGrosze\":62000,\"booked\":true,\"address\":\"ul. Kuźnicza 10\","
                + "\"link\":\"https://booking.com\",\"note\":\"Klucze w skrytce\"}";

        api.putJson("/stays/" + id, apartment)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stays[0].name").value("Apartament Stare Miasto"))
                .andExpect(jsonPath("$.stays[0].priceGrosze").value(62000))
                .andExpect(jsonPath("$.stays[0].booked").value(true));
        api.putJson("/stays/" + id, apartment).andExpect(status().isOk()).andExpect(jsonPath("$.stays", hasSize(1)));

        api.patchJson("/stays/" + id, "{\"version\":1,\"price\":{},\"checkIn\":\"\",\"booked\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stays[0].priceGrosze").value(nullValue()))
                .andExpect(jsonPath("$.stays[0].checkIn").value(nullValue()))
                .andExpect(jsonPath("$.stays[0].booked").value(false))
                .andExpect(jsonPath("$.stays[0].address").value("ul. Kuźnicza 10"))
                .andExpect(jsonPath("$.stays[0].startsOn").value("2099-02-13"));
        api.patchJson("/stays/" + id, "{\"version\":2,\"price\":{\"grosze\":58000},\"dates\":{}}")
                .andExpect(jsonPath("$.stays[0].priceGrosze").value(58000))
                .andExpect(jsonPath("$.stays[0].startsOn").value(nullValue()));
        api.patchJson("/stays/" + id, "{\"version\":2,\"note\":\"x\"}").andExpect(status().isConflict());
        api.patchJson("/stays/" + id, "{\"version\":3,\"price\":{\"grosze\":-1}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.price"));
    }

    @Test
    void addsCostsInZlotyAndInOtherCurrenciesWithTheTypedRate() throws Exception {
        api.addCost(wroclaw, "\"name\":\"Pociąg\",\"amount\":21000,\"currency\":\"pln\",\"paidBy\":\"owner\"");
        api.addCost(wroclaw, "\"name\":\"Lot\",\"amount\":8900,\"currency\":\"EUR\",\"rate\":4.27");

        api.read("/trips/" + wroclaw)
                .andExpect(jsonPath("$.costs[*].name", contains("Pociąg", "Lot")))
                .andExpect(jsonPath("$.costs[0].currency").value("PLN"))
                .andExpect(jsonPath("$.costs[0].grosze").value(21000))
                .andExpect(jsonPath("$.costs[0].rate").value(1.0))
                .andExpect(jsonPath("$.costs[1].grosze").value(38003))
                .andExpect(jsonPath("$.costs[1].paidBy").value(nullValue()))
                .andExpect(jsonPath("$.settlement.totalGrosze").value(59003))
                .andExpect(jsonPath("$.settlement.plannedGrosze").value(38003))
                .andExpect(jsonPath("$.settlement.paid[0].personId").value("owner"))
                .andExpect(jsonPath("$.settlement.paid[0].grosze").value(21000));
        api.read("/trips").andExpect(jsonPath("$[0].totalGrosze").value(59003));
    }

    @Test
    void keepsTheRateWhileTheCurrencyStaysAndMarksACostPaidOrPlanned() throws Exception {
        String lot = api.addCost(wroclaw, "\"name\":\"Lot\",\"amount\":8900,\"currency\":\"EUR\",\"rate\":4.27");

        api.patchJson("/costs/" + lot, "{\"version\":1,\"amount\":10000,\"paidBy\":\"owner\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.costs[0].rate").value(4.27))
                .andExpect(jsonPath("$.costs[0].grosze").value(42700))
                .andExpect(jsonPath("$.costs[0].paidBy").value("owner"));
        api.patchJson("/costs/" + lot, "{\"version\":2,\"currency\":\"PLN\",\"paidBy\":\"\"}")
                .andExpect(jsonPath("$.costs[0].rate").value(1.0))
                .andExpect(jsonPath("$.costs[0].grosze").value(10000))
                .andExpect(jsonPath("$.costs[0].paidBy").value(nullValue()));
        api.patchJson("/costs/" + lot, "{\"version\":2,\"name\":\"x\"}").andExpect(status().isConflict());
    }

    @Test
    void tellsWhenTheBankDoesNotAnswerForACostWithoutARate() throws Exception {
        api.putJson(
                        "/costs/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Lot\"," + "\"amount\":8900,\"currency\":\"EUR\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("trips.rates.unavailable"));
        api.read("/rates/EUR")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("trips.rates.unavailable"));
        api.read("/rates/pln")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rate").value(1.0));
    }

    @Test
    void refusesBrokenAmountsCurrenciesRatesAndPayers() throws Exception {
        api.putJson(
                        "/costs/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Lot\"," + "\"amount\":0,\"currency\":\"PLN\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.amount"));
        api.putJson(
                        "/costs/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Lot\"," + "\"amount\":100,\"currency\":\"EURO\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.currency"));
        api.putJson(
                        "/costs/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Lot\","
                                + "\"amount\":100,\"currency\":\"EUR\",\"rate\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.rate"));
        api.putJson(
                        "/costs/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Lot\","
                                + "\"amount\":100,\"currency\":\"PLN\",\"paidBy\":\"Robert'); DROP\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.person"));
        api.read("/rates/E1").andExpect(status().isBadRequest());
    }
}
