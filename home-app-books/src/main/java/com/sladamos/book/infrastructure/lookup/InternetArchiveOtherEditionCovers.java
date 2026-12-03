package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.EditionTitle;
import com.sladamos.book.application.lookup.FoundCover;
import com.sladamos.book.application.lookup.OtherEditionCovers;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class InternetArchiveOtherEditionCovers implements OtherEditionCovers {

    private static final String KEY_PREFIX = "ia-";

    private static final String COVER_ID = "ia-[A-Za-z0-9._-]{1,100}";

    private static final String QUERY_SYMBOLS = "[\"():\\[\\]{}^~*?\\\\/!+&|-]";

    private static final Set<String> POLISH = Set.of("pol", "polish", "polski");

    private static final int SEARCHED_ITEMS = 10;

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    public InternetArchiveOtherEditionCovers(
            LookupHttpClient lookupHttpClient, LookupProperties lookupProperties, ObjectMapper objectMapper) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<String> coverIdsOf(EditionTitle editionTitle) {
        String title = plainWords(editionTitle.title());
        if (title.isBlank()) {
            return List.of();
        }
        String surname = surnameOf(editionTitle.author());
        String query = "title:(" + title + ")" + (surname.isBlank() ? "" : " AND creator:(" + surname + ")")
                + " AND mediatype:texts";
        URI uri = URI.create(lookupProperties.internetArchiveUrl() + "/advancedsearch.php?q=" + encoded(query)
                + "&fl%5B%5D=identifier&fl%5B%5D=language&rows=" + SEARCHED_ITEMS + "&output=json");
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        return body.map(objectMapper::readTree).map(this::coverIdsIn).orElse(List.of());
    }

    @Override
    public boolean knows(String coverId) {
        return coverId.matches(COVER_ID);
    }

    @Override
    public Optional<FoundCover> coverOf(String coverId) {
        String identifier = coverId.substring(KEY_PREFIX.length());
        URI large =
                URI.create(lookupProperties.internetArchiveUrl() + "/download/" + identifier + "/page/cover_w600.jpg");
        try {
            Optional<FoundCover> cover = lookupHttpClient.image(large);
            if (cover.isPresent()) {
                return cover;
            }
        } catch (LookupFailedException exception) {
            return thumbnailOf(identifier);
        }
        return thumbnailOf(identifier);
    }

    private Optional<FoundCover> thumbnailOf(String identifier) {
        URI thumbnail = URI.create(lookupProperties.internetArchiveUrl() + "/services/img/" + identifier);
        return lookupHttpClient.image(thumbnail);
    }

    private List<String> coverIdsIn(JsonNode answer) {
        List<String> polish = new ArrayList<>();
        List<String> others = new ArrayList<>();
        for (JsonNode item : answer.path("response").path("docs")) {
            String identifier = item.path("identifier").asString("");
            if (knows(KEY_PREFIX + identifier)) {
                List<String> target = isPolish(item.path("language")) ? polish : others;
                target.add(KEY_PREFIX + identifier);
            }
        }
        polish.addAll(others);
        return polish;
    }

    private boolean isPolish(JsonNode language) {
        if (language.isString()) {
            return POLISH.contains(language.asString().toLowerCase(Locale.ROOT));
        }
        for (JsonNode one : language) {
            if (POLISH.contains(one.asString("").toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String plainWords(String text) {
        return text.replaceAll(QUERY_SYMBOLS, " ").replaceAll("\\s+", " ").strip();
    }

    private String surnameOf(String author) {
        String words = plainWords(author);
        int lastSpace = words.lastIndexOf(' ');
        return lastSpace < 0 ? words : words.substring(lastSpace + 1);
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
