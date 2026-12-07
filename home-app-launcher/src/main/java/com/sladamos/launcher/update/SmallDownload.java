package com.sladamos.launcher.update;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class SmallDownload {

    private static final String USER_AGENT = "HomeApp-updater";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final int LIMIT = 1024 * 1024;
    private static final int OK = 200;

    private final HttpClient httpClient;

    public SmallDownload(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public byte[] fetch(URI address) {
        HttpRequest request = HttpRequest.newBuilder(address)
                .timeout(TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                if (response.statusCode() != OK) {
                    throw new UpdateFailedException(address + " answered " + response.statusCode());
                }
                byte[] content = body.readNBytes(LIMIT + 1);
                if (content.length > LIMIT) {
                    throw new UpdateFailedException(address + " is larger than expected");
                }
                return content;
            }
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not download " + address, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new UpdateFailedException("Downloading " + address + " was interrupted", exception);
        }
    }
}
