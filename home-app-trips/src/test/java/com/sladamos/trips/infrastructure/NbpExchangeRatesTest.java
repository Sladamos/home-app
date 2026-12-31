package com.sladamos.trips.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import com.sladamos.trips.domain.exception.TripsUnavailableException;
import com.sladamos.trips.infrastructure.rates.NbpExchangeRates;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class NbpExchangeRatesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-31T10:00:00Z"), ZoneOffset.UTC);

    private final List<String> asked = new ArrayList<>();

    private final Map<String, String> answers = new HashMap<>();

    private HttpServer bank;

    private NbpExchangeRates exchangeRates;

    @BeforeEach
    void openTheBank() throws IOException {
        bank = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        bank.createContext("/rates", exchange -> {
            String path = exchange.getRequestURI().getPath();
            asked.add(path);
            String answer = answers.get(path);
            byte[] body = answer == null
                    ? "404 NotFound".getBytes(StandardCharsets.UTF_8)
                    : answer.getBytes(StandardCharsets.UTF_8);
            int status = answer == null ? 404 : answer.startsWith("{") ? 200 : 500;
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        bank.start();
        String address = "http://127.0.0.1:" + bank.getAddress().getPort() + "/rates/";
        exchangeRates = new NbpExchangeRates(
                address, Duration.ofSeconds(2), JsonMapper.builder().build(), CLOCK);
    }

    @AfterEach
    void closeTheBank() {
        bank.stop(0);
    }

    @Test
    void readsTheAverageRateOfTableAWithItsDay() {
        answers.put("/rates/a/eur/", rate("4.2187", "2026-12-30"));

        ExchangeRate rate = exchangeRates.today(new CurrencyCode("eur"));

        assertThat(rate.zloty()).isEqualByComparingTo(new BigDecimal("4.2187"));
        assertThat(rate.on()).contains(LocalDate.parse("2026-12-30"));
    }

    @Test
    void looksIntoTableBForRarerCurrencies() {
        answers.put("/rates/b/isk/", rate("0.0291", "2026-12-23"));

        ExchangeRate rate = exchangeRates.today(new CurrencyCode("ISK"));

        assertThat(rate.zloty()).isEqualByComparingTo(new BigDecimal("0.0291"));
        assertThat(asked).containsExactly("/rates/a/isk/", "/rates/b/isk/");
    }

    @Test
    void asksTheBankOnceAnHourForTheSameCurrency() {
        answers.put("/rates/a/usd/", rate("3.95", "2026-12-30"));

        exchangeRates.today(new CurrencyCode("USD"));
        exchangeRates.today(new CurrencyCode("USD"));

        assertThat(asked).containsExactly("/rates/a/usd/");
    }

    @Test
    void tellsAnUnknownCurrencyFromABankThatDoesNotAnswer() {
        assertThatThrownBy(() -> exchangeRates.today(new CurrencyCode("XYZ")))
                .isInstanceOf(TripsRuleViolationException.class)
                .hasMessage("trips.rates.unknown");

        answers.put("/rates/a/gbp/", "Internal error");
        assertThatThrownBy(() -> exchangeRates.today(new CurrencyCode("GBP")))
                .isInstanceOf(TripsUnavailableException.class)
                .hasMessage("trips.rates.unavailable");

        answers.put("/rates/a/chf/", "{\"rates\":[]}");
        assertThatThrownBy(() -> exchangeRates.today(new CurrencyCode("CHF")))
                .isInstanceOf(TripsUnavailableException.class);

        bank.stop(0);
        assertThatThrownBy(() -> exchangeRates.today(new CurrencyCode("NOK")))
                .isInstanceOf(TripsUnavailableException.class);
    }

    private String rate(String mid, String day) {
        return "{\"table\":\"A\",\"rates\":[{\"no\":\"252/A/NBP/2026\",\"effectiveDate\":\"" + day + "\",\"mid\":" + mid
                + "}]}";
    }
}
