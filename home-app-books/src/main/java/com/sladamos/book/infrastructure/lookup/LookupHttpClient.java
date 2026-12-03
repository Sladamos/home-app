package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundCover;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class LookupHttpClient {

    private static final String USER_AGENT = "HomeAppBooks/1.1 (personal book library)";

    private static final int NOT_FOUND = 404;

    private static final int FIRST_ERROR = 300;

    private static final Set<Integer> SLOW_DOWN_ANSWERS = Set.of(429, 503);

    private static final int SMALLEST_COVER = 1000;

    private final HttpClient httpClient;

    private final LookupProperties lookupProperties;

    private final Clock clock;

    private final HostRestPeriods hostRestPeriods;

    private final Map<String, Instant> nextFreeTurns = new HashMap<>();

    public LookupHttpClient(LookupProperties lookupProperties, Clock clock, HostRestPeriods hostRestPeriods) {
        this.lookupProperties = lookupProperties;
        this.clock = clock;
        this.hostRestPeriods = hostRestPeriods;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(lookupProperties.timeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public Optional<String> text(URI uri, String accept) {
        Optional<HttpResponse<byte[]>> response = send(uri, accept);
        return response.map(found -> new String(found.body(), StandardCharsets.UTF_8));
    }

    public Optional<FoundCover> image(URI uri) {
        Optional<HttpResponse<byte[]>> response = send(uri, "image/*");
        return response.filter(found -> found.body().length >= SMALLEST_COVER)
                .map(found -> new FoundCover(
                        found.body(),
                        found.headers()
                                .firstValue("Content-Type")
                                .filter(type -> type.startsWith("image/"))
                                .orElse("image/jpeg")));
    }

    private Optional<HttpResponse<byte[]>> send(URI uri, String accept) {
        if (hostRestPeriods.isResting(uri.getHost())) {
            throw new LookupFailedException(uri.getHost() + " asked us to slow down");
        }
        waitForTurn(uri.getHost());
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(lookupProperties.timeout())
                .header("User-Agent", USER_AGENT)
                .header("Accept", accept)
                .GET()
                .build();
        HttpResponse<byte[]> response = sent(request);
        if (response.statusCode() == NOT_FOUND) {
            return Optional.empty();
        }
        if (SLOW_DOWN_ANSWERS.contains(response.statusCode())) {
            hostRestPeriods.rest(uri.getHost(), response.headers().firstValue("Retry-After"));
        }
        if (response.statusCode() >= FIRST_ERROR) {
            throw new LookupFailedException(uri.getHost() + " answered " + response.statusCode());
        }
        return Optional.of(response);
    }

    private HttpResponse<byte[]> sent(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException exception) {
            throw new LookupFailedException(request.uri().getHost() + " did not answer", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LookupFailedException(request.uri().getHost() + " call was interrupted", exception);
        }
    }

    private void waitForTurn(String host) {
        Duration wait = reserveTurn(host);
        if (wait.isPositive()) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new LookupFailedException(host + " call was interrupted", exception);
            }
        }
    }

    private synchronized Duration reserveTurn(String host) {
        Instant now = clock.instant();
        Instant turn = nextFreeTurns.getOrDefault(host, now);
        Instant start = turn.isAfter(now) ? turn : now;
        nextFreeTurns.put(host, start.plus(lookupProperties.gapBetweenCalls()));
        return Duration.between(now, start);
    }
}
