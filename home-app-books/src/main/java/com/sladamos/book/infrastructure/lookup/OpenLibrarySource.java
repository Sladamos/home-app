package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.BookDataSource;
import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundEditionBuilder;
import com.sladamos.book.application.lookup.FoundGenre;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class OpenLibrarySource implements BookDataSource {

    private static final Pattern YEAR = Pattern.compile("(\\d{4})");

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    public OpenLibrarySource(
            LookupHttpClient lookupHttpClient, LookupProperties lookupProperties, ObjectMapper objectMapper) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
    }

    @Override
    public LookupSource source() {
        return LookupSource.OPEN_LIBRARY;
    }

    @Override
    public Optional<FoundEdition> find(Isbn isbn) {
        String key = "ISBN:" + isbn.digits();
        URI uri = URI.create(lookupProperties.openLibraryUrl() + "/api/books?format=json&jscmd=data&bibkeys=" + key);
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        return body.map(objectMapper::readTree)
                .map(answer -> answer.path(key))
                .filter(book -> !book.isMissingNode())
                .map(this::editionOf);
    }

    private FoundEdition editionOf(JsonNode book) {
        FoundEditionBuilder builder = new FoundEditionBuilder();
        textOf(book.path("title")).ifPresent(builder::title);
        for (JsonNode author : book.path("authors")) {
            textOf(author.path("name")).ifPresent(builder::author);
        }
        for (JsonNode publisher : book.path("publishers")) {
            textOf(publisher.path("name")).ifPresent(builder::publisher);
            break;
        }
        textOf(book.path("publish_date")).flatMap(this::yearOf).ifPresent(builder::publicationYear);
        if (book.path("number_of_pages").isInt()) {
            builder.pageCount(book.path("number_of_pages").asInt());
        }
        for (JsonNode subject : book.path("subjects")) {
            textOf(subject.path("name"))
                    .map(name -> new FoundGenre(name, false))
                    .ifPresent(builder::genre);
        }
        return builder.build();
    }

    private Optional<String> textOf(JsonNode node) {
        return node.isString()
                ? Optional.of(node.asString().strip()).filter(text -> !text.isEmpty())
                : Optional.empty();
    }

    private Optional<Integer> yearOf(String date) {
        Matcher matcher = YEAR.matcher(date);
        return matcher.find() ? Optional.of(Integer.valueOf(matcher.group(1))) : Optional.empty();
    }
}
