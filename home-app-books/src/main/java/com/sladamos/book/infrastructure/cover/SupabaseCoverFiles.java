package com.sladamos.book.infrastructure.cover;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "books.covers.storage", havingValue = "supabase")
public class SupabaseCoverFiles implements CoverFiles {

    private final RestClient restClient;

    private final String bucket;

    public SupabaseCoverFiles(RestClient.Builder restClientBuilder, SupabaseStorageProperties properties) {
        if (properties.url() == null || properties.url().isBlank()) {
            throw new IllegalStateException("books.covers.supabase.url must be set to store covers in Supabase");
        }
        if (properties.serviceKey() == null || properties.serviceKey().isBlank()) {
            throw new IllegalStateException(
                    "books.covers.supabase.service-key must be set to store covers in Supabase");
        }
        this.bucket = properties.bucket();
        this.restClient = restClientBuilder
                .baseUrl(properties.url() + "/storage/v1")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.serviceKey())
                .defaultHeader("apikey", properties.serviceKey())
                .build();
    }

    @Override
    public void write(String name, byte[] content) {
        restClient
                .post()
                .uri(uriBuilder ->
                        uriBuilder.path("/object/" + bucket + "/" + name).build())
                .contentType(MediaType.IMAGE_JPEG)
                .header("x-upsert", "true")
                .body(content)
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public Optional<byte[]> read(String name) {
        return restClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/object/authenticated/" + bucket + "/" + name)
                        .build())
                .exchange((request, response) -> downloaded(response));
    }

    @Override
    public void delete(String name) {
        restClient
                .delete()
                .uri(uriBuilder ->
                        uriBuilder.path("/object/" + bucket + "/" + name).build())
                .exchange((request, response) -> {
                    byte[] body = response.getBody().readAllBytes();
                    HttpStatusCode status = response.getStatusCode();
                    if (!status.is2xxSuccessful() && !isMissing(status, body)) {
                        throw failure(status, body);
                    }
                    return name;
                });
    }

    private Optional<byte[]> downloaded(ClientHttpResponse response) throws IOException {
        byte[] body = response.getBody().readAllBytes();
        HttpStatusCode status = response.getStatusCode();
        if (status.is2xxSuccessful()) {
            return Optional.of(body);
        }
        if (isMissing(status, body)) {
            return Optional.empty();
        }
        throw failure(status, body);
    }

    private boolean isMissing(HttpStatusCode status, byte[] body) {
        String text = new String(body, StandardCharsets.UTF_8);
        return status.value() == 404 || text.contains("not_found");
    }

    private IllegalStateException failure(HttpStatusCode status, byte[] body) {
        String text = new String(body, StandardCharsets.UTF_8);
        return new IllegalStateException("Supabase Storage answered " + status.value() + ": " + text);
    }
}
