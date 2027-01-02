package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class GameWebClient {

    private static final String CLIENT_NAME = "HomeApp-Sport";

    private final GameWebProperties gameWebProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GameWebClient(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.gameWebProperties = gameWebProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(gameWebProperties.answerTimeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public GameWebAnswer ask(GameWebQuestion question) {
        HttpRequest.Builder request = HttpRequest.newBuilder(question.address())
                .timeout(gameWebProperties.answerTimeout())
                .header("Accept", "application/json")
                .header("User-Agent", CLIENT_NAME)
                .GET();
        question.headers().forEach(request::header);
        try {
            HttpResponse<String> response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
            Duration waitFor = response.headers()
                    .firstValue("Retry-After")
                    .filter(seconds -> seconds.strip().matches("\\d{1,6}"))
                    .map(seconds -> Duration.ofSeconds(Long.parseLong(seconds.strip())))
                    .orElse(Duration.ZERO);
            return new GameWebAnswer(response.statusCode(), response.body(), waitFor);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(question.unavailable(), exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new SportServiceUnavailableException(question.unavailable(), exception);
        }
    }

    public JsonNode jsonOf(GameWebAnswer answer, String unavailable) {
        try {
            return objectMapper.readTree(answer.body());
        } catch (JacksonException exception) {
            throw new SportServiceUnavailableException(unavailable, exception);
        }
    }
}
