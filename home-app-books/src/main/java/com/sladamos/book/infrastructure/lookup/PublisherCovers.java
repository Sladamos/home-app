package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.application.lookup.LinkedCovers;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PublisherCovers implements LinkedCovers {

    private static final Set<String> WEB_SCHEMES = Set.of("http", "https");

    private final LookupHttpClient lookupHttpClient;

    public PublisherCovers(LookupHttpClient lookupHttpClient) {
        this.lookupHttpClient = lookupHttpClient;
    }

    @Override
    public Optional<FoundCover> download(String link) {
        Optional<URI> uri = webAddressOf(link);
        return uri.flatMap(lookupHttpClient::image);
    }

    private Optional<URI> webAddressOf(String link) {
        try {
            URI uri = new URI(link.strip());
            boolean web = uri.getScheme() != null && WEB_SCHEMES.contains(uri.getScheme()) && uri.getHost() != null;
            return web ? Optional.of(uri) : Optional.empty();
        } catch (URISyntaxException exception) {
            return Optional.empty();
        }
    }
}
