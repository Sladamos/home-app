package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withRawStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

class SupabaseCoverFilesTest {

    private static final String OBJECTS = "https://project.supabase.co/storage/v1/object/";

    private final SupabaseStorageProperties properties =
            new SupabaseStorageProperties("https://project.supabase.co", "covers", "service-key");

    private final RestClient.Builder restClientBuilder = RestClient.builder();

    private final MockRestServiceServer supabase =
            MockRestServiceServer.bindTo(restClientBuilder).build();

    private final SupabaseCoverFiles supabaseCoverFiles = new SupabaseCoverFiles(restClientBuilder, properties);

    @Test
    void shouldUploadFileWithServiceKey() {
        supabase.expect(requestTo(OBJECTS + "covers/a-full.jpg"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer service-key"))
                .andExpect(header("apikey", "service-key"))
                .andExpect(header("x-upsert", "true"))
                .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE))
                .andExpect(content().bytes(new byte[] {1, 2}))
                .andRespond(withSuccess());

        supabaseCoverFiles.write("a-full.jpg", new byte[] {1, 2});

        supabase.verify();
    }

    @Test
    void shouldReportFailedUpload() {
        supabase.expect(requestTo(OBJECTS + "covers/a-full.jpg")).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> supabaseCoverFiles.write("a-full.jpg", new byte[] {1}))
                .isInstanceOf(RestClientResponseException.class);
    }

    @Test
    void shouldDownloadExistingFile() {
        supabase.expect(requestTo(OBJECTS + "authenticated/covers/a-full.jpg"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer service-key"))
                .andRespond(withSuccess(new byte[] {7, 8}, MediaType.IMAGE_JPEG));

        assertThat(supabaseCoverFiles.read("a-full.jpg"))
                .hasValueSatisfying(bytes -> assertThat(bytes).containsExactly(7, 8));
    }

    @Test
    void shouldTreatMissingFileAsEmpty() {
        supabase.expect(requestTo(OBJECTS + "authenticated/covers/gone-full.jpg"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        supabase.expect(requestTo(OBJECTS + "authenticated/covers/gone-thumbnail.jpg"))
                .andRespond(withRawStatus(400)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statusCode\":\"404\",\"error\":\"not_found\",\"message\":\"Object not found\"}"));

        assertThat(supabaseCoverFiles.read("gone-full.jpg")).isEmpty();
        assertThat(supabaseCoverFiles.read("gone-thumbnail.jpg")).isEmpty();
    }

    @Test
    void shouldReportFailedDownload() {
        supabase.expect(requestTo(OBJECTS + "authenticated/covers/a-full.jpg"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("invalid key"));

        assertThatThrownBy(() -> supabaseCoverFiles.read("a-full.jpg"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Supabase Storage answered 401: invalid key");
    }

    @Test
    void shouldDeleteFileAndIgnoreMissingOne() {
        supabase.expect(requestTo(OBJECTS + "covers/a-full.jpg"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess());
        supabase.expect(requestTo(OBJECTS + "covers/a-full.jpg")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        supabaseCoverFiles.delete("a-full.jpg");
        supabaseCoverFiles.delete("a-full.jpg");

        supabase.verify();
    }

    @Test
    void shouldReportFailedDelete() {
        supabase.expect(requestTo(OBJECTS + "covers/a-full.jpg"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).body("down"));

        assertThatThrownBy(() -> supabaseCoverFiles.delete("a-full.jpg"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Supabase Storage answered 500: down");
    }

    @Test
    void shouldRequireUrlAndServiceKey() {
        SupabaseStorageProperties withoutUrl = new SupabaseStorageProperties(" ", "covers", "service-key");
        SupabaseStorageProperties withoutKey =
                new SupabaseStorageProperties("https://project.supabase.co", "covers", null);
        SupabaseStorageProperties nothing = new SupabaseStorageProperties(null, "covers", "");
        SupabaseStorageProperties blankKey =
                new SupabaseStorageProperties("https://project.supabase.co", "covers", "  ");
        RestClient.Builder builder = RestClient.builder();

        assertThatThrownBy(() -> new SupabaseCoverFiles(builder, withoutUrl))
                .hasMessage("books.covers.supabase.url must be set to store covers in Supabase");
        assertThatThrownBy(() -> new SupabaseCoverFiles(builder, withoutKey))
                .hasMessage("books.covers.supabase.service-key must be set to store covers in Supabase");
        assertThatThrownBy(() -> new SupabaseCoverFiles(builder, blankKey))
                .hasMessage("books.covers.supabase.service-key must be set to store covers in Supabase");
        assertThatThrownBy(() -> new SupabaseCoverFiles(builder, nothing))
                .hasMessage("books.covers.supabase.url must be set to store covers in Supabase");
    }
}
