package com.sladamos.finance.infrastructure.picture;

import com.sladamos.finance.domain.picture.LinkedPicture;
import com.sladamos.finance.domain.picture.LinkedPictures;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class WebLinkedPictures implements LinkedPictures {

    private static final Set<String> WEB_SCHEMES = Set.of("http", "https");

    private static final int MOST_REDIRECTS = 5;

    private static final int FIRST_REDIRECT = 300;

    private static final int FIRST_CLIENT_ERROR = 400;

    private static final int LARGEST_PICTURE = 5 * 1024 * 1024;

    private static final int IPV6_LENGTH = 16;

    private static final int UNIQUE_LOCAL_MASK = 0xfe;

    private static final int UNIQUE_LOCAL_PREFIX = 0xfc;

    private static final String USER_AGENT = "HomeApp";

    private final FinancePictureProperties financePictureProperties;

    private final HttpClient httpClient;

    public WebLinkedPictures(FinancePictureProperties financePictureProperties) {
        this.financePictureProperties = financePictureProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(financePictureProperties.timeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public Optional<LinkedPicture> download(String link) {
        Optional<URI> address = webAddressOf(link);
        if (address.isEmpty()) {
            return Optional.empty();
        }
        try {
            return followed(address.get());
        } catch (IOException exception) {
            return Optional.empty();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private Optional<LinkedPicture> followed(URI link) throws IOException, InterruptedException {
        URI address = link;
        for (int redirect = 0; redirect <= MOST_REDIRECTS; redirect++) {
            if (!isAllowed(address)) {
                return Optional.empty();
            }
            HttpResponse<InputStream> response =
                    httpClient.send(requestOf(address), HttpResponse.BodyHandlers.ofInputStream());
            Optional<String> location = response.headers().firstValue("Location");
            boolean redirected = response.statusCode() >= FIRST_REDIRECT && response.statusCode() < FIRST_CLIENT_ERROR;
            if (!redirected || location.isEmpty()) {
                return pictureOf(response);
            }
            response.body().close();
            address = address.resolve(location.get());
        }
        return Optional.empty();
    }

    private HttpRequest requestOf(URI address) {
        return HttpRequest.newBuilder(address)
                .timeout(financePictureProperties.timeout())
                .header("User-Agent", USER_AGENT)
                .header("Accept", "image/*")
                .GET()
                .build();
    }

    private Optional<LinkedPicture> pictureOf(HttpResponse<InputStream> response) throws IOException {
        try (InputStream body = response.body()) {
            String contentType = response.headers().firstValue("Content-Type").orElse("");
            if (response.statusCode() >= FIRST_REDIRECT || !contentType.startsWith("image/")) {
                return Optional.empty();
            }
            byte[] image = body.readNBytes(LARGEST_PICTURE + 1);
            if (image.length == 0 || image.length > LARGEST_PICTURE) {
                return Optional.empty();
            }
            String type = contentType.split(";")[0].strip();
            return Optional.of(new LinkedPicture(image, type));
        }
    }

    private Optional<URI> webAddressOf(String link) {
        try {
            URI uri = new URI(link == null ? "" : link.strip());
            boolean web = uri.getScheme() != null && WEB_SCHEMES.contains(uri.getScheme()) && uri.getHost() != null;
            return web ? Optional.of(uri) : Optional.empty();
        } catch (URISyntaxException exception) {
            return Optional.empty();
        }
    }

    private boolean isAllowed(URI uri) {
        if (uri.getScheme() == null || !WEB_SCHEMES.contains(uri.getScheme()) || uri.getHost() == null) {
            return false;
        }
        if (financePictureProperties.allowLocalLinks()) {
            return true;
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(uri.getHost());
            return Arrays.stream(addresses).noneMatch(this::isLocal);
        } catch (UnknownHostException exception) {
            return false;
        }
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
