package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundIsbnCandidate;
import com.sladamos.book.application.lookup.IsbnCandidateSource;
import com.sladamos.book.application.lookup.IsbnCandidatesQuery;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class NationalLibraryIsbnSearch implements IsbnCandidateSource {

    private static final int SEARCHED_RECORDS = 20;

    private static final String PRINTED_BOOK = "książka";

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    private final MarcRecordReader marcRecordReader;

    private final MarcEditionReader marcEditionReader;

    private final IsbnForms isbnForms;

    public NationalLibraryIsbnSearch(
            LookupHttpClient lookupHttpClient,
            LookupProperties lookupProperties,
            ObjectMapper objectMapper,
            MarcRecordReader marcRecordReader,
            MarcEditionReader marcEditionReader,
            IsbnForms isbnForms) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
        this.marcRecordReader = marcRecordReader;
        this.marcEditionReader = marcEditionReader;
        this.isbnForms = isbnForms;
    }

    @Override
    public LookupSource source() {
        return LookupSource.NATIONAL_LIBRARY;
    }

    @Override
    public List<FoundIsbnCandidate> candidatesFor(IsbnCandidatesQuery query) {
        String author = surnameOf(query.author())
                .map(surname -> "&author=" + encoded(surname))
                .orElse("");
        String search = "/api/institutions/bibs.json?limit=" + SEARCHED_RECORDS + "&title="
                + encoded(query.title().value()) + author;
        Stream<String> ofTheYear = Stream.ofNullable(query.year()).map(year -> search + "&publicationYear=" + year);
        return Stream.concat(ofTheYear, Stream.of(search))
                .flatMap(path -> candidatesAt(path).stream())
                .toList();
    }

    private List<FoundIsbnCandidate> candidatesAt(String path) {
        URI uri = URI.create(lookupProperties.nationalLibraryUrl() + path);
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        return body.map(this::candidatesIn).orElse(List.of());
    }

    private List<FoundIsbnCandidate> candidatesIn(String json) {
        JsonNode bibs = objectMapper.readTree(json).path("bibs");
        return StreamSupport.stream(bibs.spliterator(), false)
                .filter(this::isPrintedBook)
                .map(bib -> marcRecordReader.read(bib.path("marc")))
                .flatMap(marcRecord -> candidateOf(marcRecord).stream())
                .toList();
    }

    private boolean isPrintedBook(JsonNode bib) {
        String kind = bib.path("kind").asString("");
        return kind.isEmpty() || kind.toLowerCase(Locale.ROOT).contains(PRINTED_BOOK);
    }

    private Optional<FoundIsbnCandidate> candidateOf(MarcRecord marcRecord) {
        Optional<Isbn> isbn = marcEditionReader.writtenIsbnsOf(marcRecord).stream()
                .flatMap(written -> isbnForms.isbnIn(written).stream())
                .findFirst();
        return isbn.map(found -> {
            FoundEdition edition =
                    marcEditionReader.editionOf(marcRecord, found).build();
            return new FoundIsbnCandidate(
                    found, edition.title(), edition.authors(), edition.publisher(), edition.publicationYear());
        });
    }

    private Optional<String> surnameOf(String author) {
        if (author == null || author.isBlank()) {
            return Optional.empty();
        }
        String[] words = author.strip().split("\\s+");
        return Optional.of(words[words.length - 1]);
    }

    private String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
