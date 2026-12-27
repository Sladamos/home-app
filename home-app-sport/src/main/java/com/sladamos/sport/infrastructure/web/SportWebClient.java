package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class SportWebClient {

    private static final int SUCCESS = 200;

    private final SportWebProperties sportWebProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public SportWebClient(SportWebProperties sportWebProperties, ObjectMapper objectMapper) {
        this.sportWebProperties = sportWebProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(sportWebProperties.answerTimeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public JsonNode json(URI address, String unavailable) {
        HttpRequest request = HttpRequest.newBuilder(address)
                .timeout(sportWebProperties.answerTimeout())
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != SUCCESS) {
                throw new SportServiceUnavailableException(unavailable, null);
            }
            return objectMapper.readTree(response.body());
        } catch (IOException | JacksonException exception) {
            throw new SportServiceUnavailableException(unavailable, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new SportServiceUnavailableException(unavailable, exception);
        }
    }
}
