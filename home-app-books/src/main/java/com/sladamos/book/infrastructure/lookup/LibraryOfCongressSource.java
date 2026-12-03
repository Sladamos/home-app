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
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

@Component
public class LibraryOfCongressSource implements BookDataSource {

    private static final String POLISH_ISBN = "97883";

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final XmlDocuments xmlDocuments;

    private final MarcRecordReader marcRecordReader;

    private final MarcEditionReader marcEditionReader;

    private final EnglishTitles englishTitles;

    public LibraryOfCongressSource(
            LookupHttpClient lookupHttpClient,
            LookupProperties lookupProperties,
            XmlDocuments xmlDocuments,
            MarcRecordReader marcRecordReader,
            MarcEditionReader marcEditionReader,
            EnglishTitles englishTitles) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.xmlDocuments = xmlDocuments;
        this.marcRecordReader = marcRecordReader;
        this.marcEditionReader = marcEditionReader;
        this.englishTitles = englishTitles;
    }

    @Override
    public LookupSource source() {
        return LookupSource.LIBRARY_OF_CONGRESS;
    }

    @Override
    public Optional<FoundEdition> find(Isbn isbn) {
        if (isbn.digits().startsWith(POLISH_ISBN)) {
            return Optional.empty();
        }
        URI uri = URI.create(lookupProperties.libraryOfCongressUrl()
                + "?version=1.1&operation=searchRetrieve&maximumRecords=5&recordSchema=marcxml&query=bath.isbn%3D"
                + isbn.digits());
        Optional<String> body = lookupHttpClient.text(uri, "application/xml");
        return body.map(xmlDocuments::rootOf)
                .map(this::recordsOf)
                .flatMap(marcRecords -> marcEditionReader.recordOf(marcRecords, isbn))
                .map(marcRecord -> editionOf(marcRecord, isbn));
    }

    private List<MarcRecord> recordsOf(Element answer) {
        List<Element> records = xmlDocuments.descendants(answer, "record");
        return records.stream().map(marcRecordReader::readXml).toList();
    }

    private FoundEdition editionOf(MarcRecord marcRecord, Isbn isbn) {
        FoundEditionBuilder builder = marcEditionReader.editionOf(marcRecord, isbn);
        FoundEdition found = builder.build();
        Optional.ofNullable(found.title()).map(englishTitles::titleCased).ifPresent(builder::title);
        marcEditionReader.genreTermsOf(marcRecord).stream()
                .map(term -> new FoundGenre(term, false))
                .forEach(builder::genre);
        return builder.build();
    }
}
