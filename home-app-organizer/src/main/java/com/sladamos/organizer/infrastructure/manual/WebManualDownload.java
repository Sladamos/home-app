package com.sladamos.organizer.infrastructure.manual;

import com.sladamos.organizer.domain.equipment.ManualContent;
import com.sladamos.organizer.domain.equipment.ManualDownload;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class WebManualDownload implements ManualDownload {

    private static final String UNREACHABLE = "organizer.manual.unreachable";
    private static final Set<String> WEB_SCHEMES = Set.of("http", "https");
    private static final int MOST_REDIRECTS = 5;
    private static final int SUCCESS = 200;
    private static final int FIRST_REDIRECT = 300;
    private static final int FIRST_CLIENT_ERROR = 400;
    private static final int IPV6_LENGTH = 16;
    private static final int UNIQUE_LOCAL_MASK = 0xfe;
    private static final int UNIQUE_LOCAL_PREFIX = 0xfc;

    private final ManualDownloadProperties manualDownloadProperties;
    private final HttpClient httpClient;

    public WebManualDownload(ManualDownloadProperties manualDownloadProperties) {
        this.manualDownloadProperties = manualDownloadProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(manualDownloadProperties.answerTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public ManualContent download(ManualLink link) {
        byte[] content;
        try {
            content = followed(link.address());
        } catch (IOException exception) {
            throw new OrganizerRuleViolationException(UNREACHABLE);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new OrganizerRuleViolationException(UNREACHABLE);
        }
        return manualFrom(content);
    }

    private ManualContent manualFrom(byte[] content) {
        if (content.length > ManualContent.MAX_BYTES) {
            throw new OrganizerRuleViolationException("organizer.manual.tooBig");
        }
        try {
            return new ManualContent(content);
        } catch (InvalidOrganizerValueException exception) {
            throw new OrganizerRuleViolationException("organizer.manual.notPdf");
        }
    }

    private byte[] followed(URI link) throws IOException, InterruptedException {
        URI address = link;
        for (int redirect = 0; redirect <= MOST_REDIRECTS; redirect++) {
            requireAllowed(address);
            HttpResponse<InputStream> response =
                    httpClient.send(requestOf(address), HttpResponse.BodyHandlers.ofInputStream());
            Optional<String> location = response.headers().firstValue("Location");
            boolean redirected = response.statusCode() >= FIRST_REDIRECT && response.statusCode() < FIRST_CLIENT_ERROR;
            if (!redirected || location.isEmpty()) {
                return contentOf(response);
            }
            response.body().close();
            address = resolved(address, location.get());
        }
        throw new IOException("Too many redirects");
    }

    private HttpRequest requestOf(URI address) {
        return HttpRequest.newBuilder(address)
                .timeout(manualDownloadProperties.answerTimeout())
                .header("User-Agent", "HomeApp")
                .header("Accept", "application/pdf,*/*;q=0.8")
                .GET()
                .build();
    }

    private byte[] contentOf(HttpResponse<InputStream> response) throws IOException {
        InputStream body = response.body();
        CompletableFuture<Void> timeLimit = CompletableFuture.runAsync(() -> closeQuietly(body), afterFileTimeout());
        try (body) {
            if (response.statusCode() != SUCCESS) {
                throw new IOException("The manual answered with " + response.statusCode());
            }
            return body.readNBytes(ManualContent.MAX_BYTES + 1);
        } finally {
            timeLimit.cancel(false);
        }
    }

    private Executor afterFileTimeout() {
        long limit = manualDownloadProperties.fileTimeout().toMillis();
        return CompletableFuture.delayedExecutor(limit, TimeUnit.MILLISECONDS);
    }

    private void closeQuietly(InputStream body) {
        try {
            body.close();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private URI resolved(URI address, String location) throws IOException {
        try {
            return address.resolve(new URI(location));
        } catch (URISyntaxException exception) {
            throw new IOException(exception);
        }
    }

    private void requireAllowed(URI address) throws IOException {
        boolean web = address.getScheme() != null
                && WEB_SCHEMES.contains(address.getScheme().toLowerCase(Locale.ROOT))
                && address.getHost() != null;
        if (!web || !isOutsideHome(address)) {
            throw new IOException("This address is not downloaded");
        }
    }

    private boolean isOutsideHome(URI address) throws IOException {
        if (manualDownloadProperties.allowLocalLinks()) {
            return true;
        }
        InetAddress[] addresses = InetAddress.getAllByName(address.getHost());
        return Arrays.stream(addresses).noneMatch(this::isLocal);
    }

    private boolean isLocal(InetAddress address) {
        return address.isLoopbackAddress()
                || address.isSiteLocalAddress()
                || address.isLinkLocalAddress()
                || address.isAnyLocalAddress()
                || address.isMulticastAddress()
                || isUniqueLocalIpv6(address);
    }

    private boolean isUniqueLocalIpv6(InetAddress address) {
        byte[] bytes = address.getAddress();
        return bytes.length == IPV6_LENGTH && (bytes[0] & UNIQUE_LOCAL_MASK) == UNIQUE_LOCAL_PREFIX;
    }
}
