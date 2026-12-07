package com.sladamos.core.requestlog;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.util.ContentCachingRequestWrapper;

@Component
public class RequestLogFilter implements Filter {

    private static final Logger LOGGER = LoggerFactory.getLogger(RequestLogFilter.class);
    private static final String API_PREFIX = "/api/";
    private static final int LOGGED_BODY_CHARS = 2000;
    private static final int BODY_CACHE_BYTES = 64 * 1024;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        if (!httpRequest.getRequestURI().startsWith(API_PREFIX)) {
            chain.doFilter(request, response);
            return;
        }
        long start = System.nanoTime();
        String call = callOf(httpRequest);
        ContentCachingRequestWrapper cachingRequest = new ContentCachingRequestWrapper(httpRequest, BODY_CACHE_BYTES);
        try {
            chain.doFilter(cachingRequest, response);
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            LOGGER.info(
                    "{} -> {} in {} ms{}", call, httpResponse.getStatus(), millisSince(start), bodyOf(cachingRequest));
        } catch (IOException | ServletException | RuntimeException failure) {
            LOGGER.error("{} failed after {} ms{}", call, millisSince(start), bodyOf(cachingRequest), failure);
            throw failure;
        }
    }

    private String bodyOf(ContentCachingRequestWrapper request) {
        byte[] content = request.getContentAsByteArray();
        if (content.length == 0) {
            return "";
        }
        String contentType = String.valueOf(request.getContentType());
        if (!contentType.contains("json") && !contentType.startsWith("text/")) {
            return ", body " + content.length + " bytes of " + contentType;
        }
        String body = new String(content, StandardCharsets.UTF_8);
        if (body.length() <= LOGGED_BODY_CHARS) {
            return ", body " + body;
        }
        return ", body " + body.substring(0, LOGGED_BODY_CHARS) + "… (" + body.length() + " chars)";
    }

    private String callOf(HttpServletRequest request) {
        String query = request.getQueryString();
        String path = query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
        return request.getMethod() + " " + path;
    }

    private long millisSince(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
