package com.sladamos.core.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.ResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

public class SinglePageFallback implements ResourceResolver {

    private static final String INDEX_PAGE = "/index.html";
    private static final List<String> SERVER_PATHS = List.of("api/", "actuator/");

    @Override
    public Resource resolveResource(
            HttpServletRequest request,
            String requestPath,
            List<? extends Resource> locations,
            ResourceResolverChain chain) {
        Resource resource = chain.resolveResource(request, requestPath, locations);
        if (resource != null || !isPageRoute(requestPath)) {
            return resource;
        }
        String moduleIndexPage = moduleOf(requestPath) + INDEX_PAGE;
        return chain.resolveResource(request, moduleIndexPage, locations);
    }

    @Override
    public String resolveUrlPath(String resourcePath, List<? extends Resource> locations, ResourceResolverChain chain) {
        return chain.resolveUrlPath(resourcePath, locations);
    }

    private String moduleOf(String requestPath) {
        int firstSlash = requestPath.indexOf('/');
        return firstSlash < 0 ? requestPath : requestPath.substring(0, firstSlash);
    }

    private boolean isPageRoute(String requestPath) {
        boolean serverPath = SERVER_PATHS.stream().anyMatch(requestPath::startsWith);
        String lastSegment = requestPath.substring(requestPath.lastIndexOf('/') + 1);
        boolean fileRequest = lastSegment.contains(".");
        return !serverPath && !fileRequest;
    }
}
