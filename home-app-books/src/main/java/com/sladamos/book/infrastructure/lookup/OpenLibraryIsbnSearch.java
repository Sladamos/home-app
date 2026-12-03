package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundIsbnCandidate;
import com.sladamos.book.application.lookup.IsbnCandidateSource;
import com.sladamos.book.application.lookup.IsbnCandidatesQuery;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class OpenLibraryIsbnSearch implements IsbnCandidateSource {

    private static final Pattern YEAR = Pattern.compile("(\\d{4})");

    private static final int SEARCHED_WORKS = 5;

    private static final int ISBN_13 = 13;

    private static final String FIELDS =
            "key,title,author_name,editions,editions.title,editions.isbn,editions.publisher,editions.publish_date";

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    private final IsbnForms isbnForms;

    public OpenLibraryIsbnSearch(
            LookupHttpClient lookupHttpClient,
            LookupProperties lookupProperties,
            ObjectMapper objectMapper,
            IsbnForms isbnForms) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
        this.isbnForms = isbnForms;
    }

    @Override
    public LookupSource source() {
        return LookupSource.OPEN_LIBRARY;
    }

    @Override
    public List<FoundIsbnCandidate> candidatesFor(IsbnCandidatesQuery query) {
        String author = query.author() == null || query.author().isBlank()
                ? ""
                : "&author=" + encoded(query.author().strip());
        URI uri = URI.create(lookupProperties.openLibraryUrl() + "/search.json?title="
                + encoded(query.title().value()) + author + "&limit=" + SEARCHED_WORKS + "&fields=" + FIELDS);
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        return body.map(objectMapper::readTree).map(this::candidatesIn).orElse(List.of());
    }

    private List<FoundIsbnCandidate> candidatesIn(JsonNode answer) {
        List<FoundIsbnCandidate> candidates = new ArrayList<>();
        for (JsonNode work : answer.path("docs")) {
            List<String> authors = textsOf(work.path("author_name"));
            for (JsonNode edition : work.path("editions").path("docs")) {
                candidateOf(work, edition, authors).ifPresent(candidates::add);
            }
        }
        return candidates;
    }

    private Optional<FoundIsbnCandidate> candidateOf(JsonNode work, JsonNode edition, List<String> authors) {
        Optional<Isbn> isbn = isbnOf(textsOf(edition.path("isbn")));
        String title = edition.path("title").asString(work.path("title").asString(""));
        String publisher =
                textsOf(edition.path("publisher")).stream().findFirst().orElse(null);
        Integer year = textsOf(edition.path("publish_date")).stream()
                .flatMap(date -> yearOf(date).stream())
                .findFirst()
                .orElse(null);
        return isbn.map(found -> new FoundIsbnCandidate(found, title, authors, publisher, year));
    }

    private Optional<Isbn> isbnOf(List<String> writtenIsbns) {
        Optional<Isbn> isbn13 = writtenIsbns.stream()
                .filter(written -> written.length() == ISBN_13)
                .flatMap(written -> isbnForms.isbnIn(written).stream())
                .findFirst();
        return isbn13.or(() -> writtenIsbns.stream()
                .flatMap(written -> isbnForms.isbnIn(written).stream())
                .findFirst());
    }

    private Optional<Integer> yearOf(String date) {
        Matcher year = YEAR.matcher(date);
        return year.find() ? Optional.of(Integer.parseInt(year.group(1))) : Optional.empty();
    }

    private List<String> textsOf(JsonNode values) {
        List<String> texts = new ArrayList<>();
        for (JsonNode value : values) {
            String text = value.asString("").strip();
            if (!text.isEmpty()) {
                texts.add(text);
            }
        }
        return texts;
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
