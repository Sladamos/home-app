package com.sladamos.core.web;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

@Configuration
public class SinglePageConfiguration implements WebMvcConfigurer {

    private final List<String> moduleWebLocations;

    public SinglePageConfiguration(
            @Value("${home-app.web.locations:classpath:/static/}") List<String> moduleWebLocations) {
        this.moduleWebLocations = moduleWebLocations;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String[] locations = moduleWebLocations.toArray(String[]::new);
        registry.addResourceHandler("/**")
                .addResourceLocations(locations)
                .setCacheControl(CacheControl.noCache())
                .setUseLastModified(false)
                .resourceChain(true)
                .addResolver(new SinglePageFallback())
                .addResolver(new PathResourceResolver());
    }
}
