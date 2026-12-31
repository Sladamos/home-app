package com.sladamos.trips.infrastructure.rates;

import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.cost.ExchangeRates;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import com.sladamos.trips.domain.exception.TripsUnavailableException;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Average rates of the national bank, table A first and table B for rarer currencies. */
@Component
public class NbpExchangeRates implements ExchangeRates {

    private static final int SUCCESS = 200;

    private static final int MISSING = 404;

    private static final List<String> TABLES = List.of("a", "b");

    private static final Duration KEPT_RATE = Duration.ofHours(1);

    private static final String UNAVAILABLE = "trips.rates.unavailable";

    private final String address;
    private final Duration answerTimeout;
    private final JsonMapper jsonMapper;
    private final Clock clock;
    private final HttpClient httpClient;
    private final Map<CurrencyCode, KeptRate> keptRates = new ConcurrentHashMap<>();

    public NbpExchangeRates(
            @Value("${trips.rates.address}") String address,
            @Value("${trips.rates.answer-timeout}") Duration answerTimeout,
            JsonMapper jsonMapper,
            @Qualifier("tripsClock") Clock clock) {
        this.address = address.endsWith("/") ? address.substring(0, address.length() - 1) : address;
        this.answerTimeout = answerTimeout;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(answerTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public ExchangeRate today(CurrencyCode currency) {
        Instant now = clock.instant();
        Optional<KeptRate> kept = Optional.ofNullable(keptRates.get(currency))
                .filter(rate -> rate.askedAt().plus(KEPT_RATE).isAfter(now));
        if (kept.isPresent()) {
            return kept.get().rate();
        }
        ExchangeRate fresh = ask(currency);
        keptRates.put(currency, new KeptRate(fresh, now));
        return fresh;
    }

    private ExchangeRate ask(CurrencyCode currency) {
        for (String table : TABLES) {
            Optional<JsonNode> answer = answerOf(URI.create(
                    address + "/" + table + "/" + currency.value().toLowerCase(Locale.ROOT) + "/?format=json"));
            if (answer.isPresent()) {
                return rateOf(answer.get());
            }
        }
        throw new TripsRuleViolationException("trips.rates.unknown");
    }

    private ExchangeRate rateOf(JsonNode answer) {
        JsonNode rate = answer.path("rates").path(0);
        JsonNode mid = rate.path("mid");
        String day = rate.path("effectiveDate").asString("");
        if (!mid.isNumber() || day.isEmpty()) {
            throw new TripsUnavailableException(UNAVAILABLE);
        }
        return new ExchangeRate(new BigDecimal(mid.asString()), Optional.of(LocalDate.parse(day)));
    }

    private Optional<JsonNode> answerOf(URI uri) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(answerTimeout)
                .header("Accept", "application/json")
                .header("User-Agent", "HomeApp-Trips")
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == MISSING) {
                return Optional.empty();
            }
            if (response.statusCode() != SUCCESS) {
                throw new TripsUnavailableException(UNAVAILABLE);
            }
            return Optional.of(jsonMapper.readTree(response.body()));
        } catch (IOException | JacksonException | IllegalArgumentException exception) {
            throw new TripsUnavailableException(UNAVAILABLE);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TripsUnavailableException(UNAVAILABLE);
        }
    }
}
