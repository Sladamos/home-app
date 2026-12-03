package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.BookDataSource;
import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundEditionBuilder;
import com.sladamos.book.application.lookup.FoundGenre;
import com.sladamos.book.application.lookup.FoundSeries;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class WikidataSource implements BookDataSource {

    private static final String EDITION_QUERY =
            """
            SELECT ?edition WHERE {
              VALUES ?isbn { %s }
              { ?edition wdt:P212 ?isbn } UNION { ?edition wdt:P957 ?isbn }
            } LIMIT 1
            """;

    private static final String DETAILS_QUERY =
            """
            SELECT ?title ?authorLabel ?publisherLabel ?date ?pages ?languageCode ?seriesLabel ?ordinal ?genreName WHERE {
              VALUES ?edition { wd:%s }
              OPTIONAL { ?edition wdt:P1476 ?title }
              OPTIONAL { ?edition wdt:P123 ?publisher }
              OPTIONAL { ?edition wdt:P577 ?date }
              OPTIONAL { ?edition wdt:P1104 ?pages }
              OPTIONAL { ?edition wdt:P407 ?language . ?language wdt:P218 ?languageCode }
              OPTIONAL { ?edition wdt:P629 ?work }
              OPTIONAL { ?work wdt:P50 ?author }
              OPTIONAL { ?work p:P179 ?placement . ?placement ps:P179 ?series .
                         OPTIONAL { ?placement pq:P1545 ?ordinal } }
              OPTIONAL { ?work wdt:P136 ?genre . ?genre rdfs:label ?genreName FILTER(lang(?genreName) = "pl") }
              SERVICE wikibase:label { bd:serviceParam wikibase:language "pl,mul,en". }
            } LIMIT 100
            """;

    private static final String ENTITY_PREFIX = "http://www.wikidata.org/entity/";

    private static final String ENTITY_ID = "Q\\d+";

    private static final int YEAR_LENGTH = 4;

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    private final IsbnForms isbnForms;

    public WikidataSource(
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
        return LookupSource.WIKIDATA;
    }

    @Override
    public Optional<FoundEdition> find(Isbn isbn) {
        List<String> forms = new ArrayList<>(isbnForms.hyphenatedForms(isbn));
        forms.add(isbn.digits());
        String values = forms.stream().map(form -> "\"" + form + "\"").collect(Collectors.joining(" "));
        List<JsonNode> editions = rowsOf(EDITION_QUERY.formatted(values));
        Optional<String> edition = first(editions, "edition")
                .filter(uri -> uri.startsWith(ENTITY_PREFIX))
                .map(uri -> uri.substring(ENTITY_PREFIX.length()))
                .filter(id -> id.matches(ENTITY_ID));
        return edition.map(id -> rowsOf(DETAILS_QUERY.formatted(id))).map(this::editionOf);
    }

    private List<JsonNode> rowsOf(String query) {
        URI uri = URI.create(lookupProperties.wikidataUrl() + "/sparql?format=json&query="
                + URLEncoder.encode(query, StandardCharsets.UTF_8));
        Optional<String> body = lookupHttpClient.text(uri, "application/sparql-results+json");
        return body.map(objectMapper::readTree).map(this::bindingsOf).orElse(List.of());
    }

    private List<JsonNode> bindingsOf(JsonNode answer) {
        List<JsonNode> rows = new ArrayList<>();
        answer.path("results").path("bindings").forEach(rows::add);
        return rows;
    }

    private FoundEdition editionOf(List<JsonNode> rows) {
        FoundEditionBuilder builder = new FoundEditionBuilder();
        first(rows, "title").ifPresent(builder::title);
        labels(rows, "authorLabel").forEach(builder::author);
        first(rows, "publisherLabel").filter(this::isLabel).ifPresent(builder::publisher);
        first(rows, "date")
                .filter(date -> date.length() >= YEAR_LENGTH
                        && date.substring(0, YEAR_LENGTH).matches("\\d{4}"))
                .map(date -> Integer.valueOf(date.substring(0, YEAR_LENGTH)))
                .ifPresent(builder::publicationYear);
        first(rows, "pages")
                .filter(pages -> pages.matches("\\d+"))
                .map(Integer::valueOf)
                .ifPresent(builder::pageCount);
        first(rows, "languageCode").ifPresent(builder::language);
        first(rows, "seriesLabel")
                .filter(this::isLabel)
                .map(name -> new FoundSeries(
                        name,
                        first(rows, "ordinal")
                                .filter(part -> part.matches("\\d+"))
                                .map(Integer::valueOf)
                                .orElse(null)))
                .ifPresent(builder::series);
        labels(rows, "genreName").stream()
                .map(genre -> new FoundGenre(genre, true))
                .forEach(builder::genre);
        return builder.build();
    }

    private Optional<String> first(List<JsonNode> rows, String name) {
        return rows.stream()
                .map(row -> row.path(name).path("value"))
                .filter(JsonNode::isString)
                .map(value -> value.asString().strip())
                .filter(value -> !value.isEmpty())
                .findFirst();
    }

    private List<String> labels(List<JsonNode> rows, String name) {
        Set<String> labels = new LinkedHashSet<>();
        rows.stream()
                .map(row -> row.path(name).path("value"))
                .filter(JsonNode::isString)
                .map(value -> value.asString().strip())
                .filter(this::isLabel)
                .forEach(labels::add);
        return List.copyOf(labels);
    }

    private boolean isLabel(String value) {
        return !value.isEmpty() && !value.matches(ENTITY_ID);
    }
}
