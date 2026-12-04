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

    private static final int FIRST_REDIRECT = 300;

    private static final int FIRST_CLIENT_ERROR = 400;

    private static final Set<Integer> SLOW_DOWN_ANSWERS = Set.of(429, 503);

    private static final int SMALLEST_COVER = 1000;

    private static final int MOST_REDIRECTS = 5;

    private final HttpClient httpClient;

    private final HttpClient linkClient;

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
        this.linkClient = HttpClient.newBuilder()
                .connectTimeout(lookupProperties.timeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public Optional<FoundCover> linkedImage(URI link, LinkGuard linkGuard) {
        URI address = link;
        for (int redirect = 0; redirect <= MOST_REDIRECTS; redirect++) {
            if (!linkGuard.allows(address)) {
                return Optional.empty();
            }
            HttpRequest request = imageRequest(address);
            HttpResponse<byte[]> response = sent(linkClient, request);
            Optional<String> location = response.headers().firstValue("Location");
            if (!isRedirect(response) || location.isEmpty()) {
                return coverOf(response);
            }
            address = address.resolve(location.get());
        }
        return Optional.empty();
    }

    public Optional<String> text(URI uri, String accept) {
        Optional<HttpResponse<byte[]>> response = send(uri, accept);
        return response.map(found -> new String(found.body(), StandardCharsets.UTF_8));
    }

    public Optional<FoundCover> image(URI uri) {
        Optional<HttpResponse<byte[]>> response = send(uri, "image/*");
        return response.flatMap(this::coverIn);
    }

    private HttpRequest imageRequest(URI address) {
        return HttpRequest.newBuilder(address)
                .timeout(lookupProperties.timeout())
                .header("User-Agent", USER_AGENT)
                .header("Accept", "image/*")
                .GET()
                .build();
    }

    private boolean isRedirect(HttpResponse<byte[]> response) {
        return response.statusCode() >= FIRST_REDIRECT && response.statusCode() < FIRST_CLIENT_ERROR;
    }

    private Optional<FoundCover> coverOf(HttpResponse<byte[]> response) {
        if (response.statusCode() >= FIRST_REDIRECT) {
            return Optional.empty();
        }
        return coverIn(response);
    }

    private Optional<FoundCover> coverIn(HttpResponse<byte[]> response) {
        return Optional.of(response)
                .filter(found -> found.body().length >= SMALLEST_COVER)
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
        HttpResponse<byte[]> response = sent(httpClient, request);
        if (response.statusCode() == NOT_FOUND) {
            return Optional.empty();
        }
        if (SLOW_DOWN_ANSWERS.contains(response.statusCode())) {
            hostRestPeriods.rest(uri.getHost(), response.headers().firstValue("Retry-After"));
        }
        if (response.statusCode() >= FIRST_REDIRECT) {
            throw new LookupFailedException(uri.getHost() + " answered " + response.statusCode());
        }
        return Optional.of(response);
    }

    private HttpResponse<byte[]> sent(HttpClient client, HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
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
