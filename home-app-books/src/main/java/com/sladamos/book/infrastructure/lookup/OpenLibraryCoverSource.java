package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.CoverSource;
import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OpenLibraryCoverSource implements CoverSource {

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    public OpenLibraryCoverSource(LookupHttpClient lookupHttpClient, LookupProperties lookupProperties) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
    }

    @Override
    public Optional<FoundCover> coverOf(Isbn isbn) {
        URI uri = URI.create(
                lookupProperties.openLibraryCoversUrl() + "/b/isbn/" + isbn.digits() + "-L.jpg?default=false");
        return lookupHttpClient.image(uri);
    }
}
