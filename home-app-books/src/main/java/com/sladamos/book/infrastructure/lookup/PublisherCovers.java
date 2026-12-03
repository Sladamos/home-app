package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.application.lookup.LinkedCovers;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PublisherCovers implements LinkedCovers {

    private static final Set<String> WEB_SCHEMES = Set.of("http", "https");

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    public PublisherCovers(LookupHttpClient lookupHttpClient, LookupProperties lookupProperties) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
    }

    @Override
    public Optional<FoundCover> download(String link) {
        Optional<URI> uri = webAddressOf(link).filter(this::isAllowed);
        try {
            return uri.flatMap(lookupHttpClient::image);
        } catch (LookupFailedException exception) {
            return Optional.empty();
        }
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

    private boolean isAllowed(URI uri) {
        if (lookupProperties.allowLocalLinks()) {
            return true;
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(uri.getHost());
            return Arrays.stream(addresses).noneMatch(this::isLocal);
        } catch (UnknownHostException exception) {
            return false;
        }
    }

    private boolean isLocal(InetAddress address) {
        return address.isLoopbackAddress()
                || address.isSiteLocalAddress()
                || address.isLinkLocalAddress()
                || address.isAnyLocalAddress()
                || address.isMulticastAddress();
    }
}
