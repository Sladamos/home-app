package com.sladamos.core.requestlog;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class RequestLogFilter implements Filter {

    private static final Logger LOGGER = LoggerFactory.getLogger(RequestLogFilter.class);
    private static final String API_PREFIX = "/api/";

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
        try {
            chain.doFilter(request, response);
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            LOGGER.info("{} -> {} in {} ms", call, httpResponse.getStatus(), millisSince(start));
        } catch (IOException | ServletException | RuntimeException failure) {
            LOGGER.error("{} failed after {} ms", call, millisSince(start), failure);
            throw failure;
        }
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
