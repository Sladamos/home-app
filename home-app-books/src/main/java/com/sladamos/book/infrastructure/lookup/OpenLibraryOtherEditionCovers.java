package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.EditionTitle;
import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.application.lookup.OtherEditionCovers;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class OpenLibraryOtherEditionCovers implements OtherEditionCovers {

    private static final String POLISH = "pol";

    private static final String KEY_PREFIX = "ol-";

    private static final String COVER_ID = "ol-[0-9]{1,12}";

    private static final int SEARCHED_WORKS = 10;

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    public OpenLibraryOtherEditionCovers(
            LookupHttpClient lookupHttpClient, LookupProperties lookupProperties, ObjectMapper objectMapper) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<String> coverIdsOf(EditionTitle editionTitle) {
        String query = "title=" + encoded(editionTitle.title())
                + (editionTitle.author().isBlank() ? "" : "&author=" + encoded(editionTitle.author()))
                + "&fields=cover_i,language&limit=" + SEARCHED_WORKS;
        URI uri = URI.create(lookupProperties.openLibraryUrl() + "/search.json?" + query);
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        return body.map(objectMapper::readTree).map(this::coverIdsIn).orElse(List.of());
    }

    @Override
    public boolean knows(String coverId) {
        return coverId.matches(COVER_ID);
    }

    @Override
    public Optional<FoundCover> coverOf(String coverId) {
        String number = coverId.substring(KEY_PREFIX.length());
        URI uri = URI.create(lookupProperties.openLibraryCoversUrl() + "/b/id/" + number + "-L.jpg?default=false");
        return lookupHttpClient.image(uri);
    }

    private List<String> coverIdsIn(JsonNode answer) {
        List<String> polish = new ArrayList<>();
        List<String> others = new ArrayList<>();
        for (JsonNode work : answer.path("docs")) {
            JsonNode cover = work.path("cover_i");
            if (cover.isIntegralNumber()) {
                List<String> target = isPolish(work) ? polish : others;
                target.add(KEY_PREFIX + cover.asString());
            }
        }
        polish.addAll(others);
        return polish;
    }

    private boolean isPolish(JsonNode work) {
        for (JsonNode language : work.path("language")) {
            if (POLISH.equals(language.asString())) {
                return true;
            }
        }
        return false;
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
