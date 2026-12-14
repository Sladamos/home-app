package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.BookDataSource;
import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundEditionBuilder;
import com.sladamos.book.application.lookup.FoundGenre;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class NationalLibrarySource implements BookDataSource {

    private static final String NATIONAL_CATALOGUE = "institutions";

    private static final String CATALOGUE_OF_POLISH_LIBRARIES = "networks";

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    private final MarcRecordReader marcRecordReader;

    private final MarcEditionReader marcEditionReader;

    public NationalLibrarySource(
            LookupHttpClient lookupHttpClient,
            LookupProperties lookupProperties,
            ObjectMapper objectMapper,
            MarcRecordReader marcRecordReader,
            MarcEditionReader marcEditionReader) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
        this.marcRecordReader = marcRecordReader;
        this.marcEditionReader = marcEditionReader;
    }

    @Override
    public LookupSource source() {
        return LookupSource.NATIONAL_LIBRARY;
    }

    @Override
    public Optional<FoundEdition> find(Isbn isbn) {
        Optional<FoundEdition> nationalEdition = findIn(NATIONAL_CATALOGUE, isbn);
        return nationalEdition.isPresent() ? nationalEdition : findIn(CATALOGUE_OF_POLISH_LIBRARIES, isbn);
    }

    private Optional<FoundEdition> findIn(String catalogue, Isbn isbn) {
        URI uri = URI.create(lookupProperties.nationalLibraryUrl() + "/api/" + catalogue
                + "/bibs.json?limit=20&isbnIssn=" + isbn.digits());
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        List<MarcRecord> marcRecords = body.map(this::recordsOf).orElse(List.of());
        Optional<MarcRecord> edition = marcEditionReader.recordOf(marcRecords, isbn);
        if (edition.isPresent()) {
            return Optional.of(editionOf(edition.get(), isbn));
        }
        return marcEditionReader.translationOf(marcRecords, isbn).map(this::originalEditionOf);
    }

    private FoundEdition originalEditionOf(MarcRecord translation) {
        FoundEditionBuilder builder = marcEditionReader.originalEditionOf(translation);
        marcEditionReader.genreTermsOf(translation).stream()
                .map(term -> new FoundGenre(term, true))
                .forEach(builder::genre);
        return builder.build();
    }

    private List<MarcRecord> recordsOf(String json) {
        JsonNode bibs = objectMapper.readTree(json).path("bibs");
        return StreamSupport.stream(bibs.spliterator(), false)
                .map(bib -> marcRecordReader.read(bib.path("marc")))
                .toList();
    }

    private FoundEdition editionOf(MarcRecord marcRecord, Isbn isbn) {
        FoundEditionBuilder builder = marcEditionReader.editionOf(marcRecord, isbn);
        marcEditionReader.genreTermsOf(marcRecord).stream()
                .map(term -> new FoundGenre(term, true))
                .forEach(builder::genre);
        return builder.build();
    }
}
