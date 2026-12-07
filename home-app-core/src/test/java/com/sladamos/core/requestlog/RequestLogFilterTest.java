package com.sladamos.core.requestlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(OutputCaptureExtension.class)
class RequestLogFilterTest {

    private final RequestLogFilter requestLogFilter = new RequestLogFilter();

    @Test
    void shouldLogApiCallWithItsAnswer(CapturedOutput output) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/books/42");
        request.setQueryString("lookUp=true");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(204);

        requestLogFilter.doFilter(request, response, new MockFilterChain());

        assertThat(output).contains("PATCH /api/books/42?lookUp=true -> 204 in");
    }

    @Test
    void shouldNotLogPagesAndScripts(CapturedOutput output) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/main.js");

        requestLogFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(output).doesNotContain("/main.js");
    }

    @Test
    void shouldLogCallThatFailed(CapturedOutput output) {
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/books/7");
        FilterChain failingChain = (failedRequest, failedResponse) -> {
            throw new IllegalStateException("database is gone");
        };

        assertThatThrownBy(() -> requestLogFilter.doFilter(request, new MockHttpServletResponse(), failingChain))
                .isInstanceOf(IllegalStateException.class);
        assertThat(output).contains("PUT /api/books/7 failed after", "database is gone");
    }

    @Test
    void shouldLogTheBodyOfAChange(CapturedOutput output) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/books/42");
        request.setContentType("application/merge-patch+json");
        request.setContent("{\"title\":\"Diuna\"}".getBytes(StandardCharsets.UTF_8));

        requestLogFilter.doFilter(request, new MockHttpServletResponse(), readingChain());

        assertThat(output).contains("PATCH /api/books/42 -> 200 in", "body {\"title\":\"Diuna\"}");
    }

    @Test
    void shouldShortenALongBody(CapturedOutput output) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/books/7");
        request.setContentType("application/json");
        request.setContent(("{\"description\":\"" + "a".repeat(5000) + "\"}").getBytes(StandardCharsets.UTF_8));

        requestLogFilter.doFilter(request, new MockHttpServletResponse(), readingChain());

        assertThat(output).contains("… (5018 chars)").doesNotContain("a".repeat(2001));
    }

    @Test
    void shouldNotLogPicturesSent(CapturedOutput output) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/books/7/cover");
        request.setContentType("image/jpeg");
        request.setContent(new byte[] {1, 2, 3});

        requestLogFilter.doFilter(request, new MockHttpServletResponse(), readingChain());

        assertThat(output).contains("PUT /api/books/7/cover -> 200 in", "body 3 bytes of image/jpeg");
    }

    @Test
    void shouldNotLogABodyOfAReading(CapturedOutput output) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/books");

        requestLogFilter.doFilter(request, new MockHttpServletResponse(), readingChain());

        assertThat(output).contains("GET /api/books -> 200 in").doesNotContain("body");
    }

    private FilterChain readingChain() {
        return (readRequest, readResponse) -> readRequest.getInputStream().readAllBytes();
    }
}
