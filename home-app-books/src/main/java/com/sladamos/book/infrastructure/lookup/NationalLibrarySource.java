package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.BookDataSource;
import com.sladamos.book.application.lookup.FoundEdition;
import com.sladamos.book.application.lookup.FoundEditionBuilder;
import com.sladamos.book.application.lookup.FoundGenre;
import com.sladamos.book.application.lookup.FoundSeries;
import com.sladamos.book.application.lookup.LookupSource;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.Isbn;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class NationalLibrarySource implements BookDataSource {

    private static final Pattern PAGES = Pattern.compile("(\\d+)(?:\\s*,\\s*\\[\\d+])?\\s*(?:s\\.|str)");

    private static final Pattern YEAR = Pattern.compile("(\\d{4})");

    private static final Pattern NUMBER = Pattern.compile("(\\d+)");

    private static final String EDGE_PUNCTUATION = "^[\\s.,;:/\\[]+|[\\s,;:/=\\]]+$";

    private static final String ELLIPSIS = "...";

    private static final String DOT = ".";

    private static final String AFTER_SLASH = "\\s*/.*$";

    private static final int YEAR_START = 7;

    private static final int YEAR_END = 11;

    private static final int LANGUAGE_START = 35;

    private static final int LANGUAGE_END = 38;

    private static final List<String> AUTHOR_ROLES = List.of("autor", "współautor");

    private final LookupHttpClient lookupHttpClient;

    private final LookupProperties lookupProperties;

    private final ObjectMapper objectMapper;

    private final MarcRecordReader marcRecordReader;

    private final PersonNames personNames;

    private final LanguageCodes languageCodes;

    public NationalLibrarySource(
            LookupHttpClient lookupHttpClient,
            LookupProperties lookupProperties,
            ObjectMapper objectMapper,
            MarcRecordReader marcRecordReader,
            PersonNames personNames,
            LanguageCodes languageCodes) {
        this.lookupHttpClient = lookupHttpClient;
        this.lookupProperties = lookupProperties;
        this.objectMapper = objectMapper;
        this.marcRecordReader = marcRecordReader;
        this.personNames = personNames;
        this.languageCodes = languageCodes;
    }

    @Override
    public LookupSource source() {
        return LookupSource.NATIONAL_LIBRARY;
    }

    @Override
    public Optional<FoundEdition> find(Isbn isbn) {
        URI uri = URI.create(lookupProperties.nationalLibraryUrl() + "/api/institutions/bibs.json?limit=20&isbnIssn="
                + isbn.digits());
        Optional<String> body = lookupHttpClient.text(uri, "application/json");
        return body.flatMap(json -> recordOf(json, isbn)).map(marcRecord -> editionOf(marcRecord, isbn));
    }

    private Optional<MarcRecord> recordOf(String json, Isbn isbn) {
        JsonNode bibs = objectMapper.readTree(json).path("bibs");
        return StreamSupport.stream(bibs.spliterator(), false)
                .map(bib -> marcRecordReader.read(bib.path("marc")))
                .filter(marcRecord -> isbnFieldOf(marcRecord, isbn).isPresent())
                .findFirst();
    }

    private Optional<MarcField> isbnFieldOf(MarcRecord marcRecord, Isbn isbn) {
        return marcRecord.fields("020").stream()
                .filter(field -> field.first("a")
                        .map(value -> digitsOf(value).equals(isbn.digits()))
                        .orElse(false))
                .findFirst();
    }

    private String digitsOf(String value) {
        return value.replaceAll("[^0-9Xx]", "").toUpperCase(Locale.ROOT);
    }

    private FoundEdition editionOf(MarcRecord marcRecord, Isbn isbn) {
        FoundEditionBuilder builder = new FoundEditionBuilder();
        titleOf(marcRecord).ifPresent(builder::title);
        authorsOf(marcRecord).forEach(builder::author);
        publisherOf(marcRecord).ifPresent(builder::publisher);
        yearOf(marcRecord).ifPresent(builder::publicationYear);
        marcRecord
                .field("300")
                .flatMap(field -> field.first("a"))
                .flatMap(this::pagesOf)
                .ifPresent(builder::pageCount);
        languageOf(marcRecord).ifPresent(builder::language);
        isbnFieldOf(marcRecord, isbn).flatMap(this::bindingOf).ifPresent(builder::binding);
        seriesOf(marcRecord).ifPresent(builder::series);
        marcRecord.fields("655").stream()
                .flatMap(field -> field.first("a").stream())
                .map(genre -> new FoundGenre(cleaned(genre), true))
                .forEach(builder::genre);
        marcRecord
                .field("520")
                .flatMap(field -> field.first("a"))
                .map(String::strip)
                .ifPresent(builder::description);
        return builder.build();
    }

    private Optional<String> titleOf(MarcRecord marcRecord) {
        return marcRecord
                .field("245")
                .map(field -> {
                    String parts = field.subfields().stream()
                            .filter(subfield -> List.of("a", "n", "p").contains(subfield.getKey()))
                            .map(subfield -> cleaned(subfield.getValue()))
                            .filter(part -> !part.isEmpty())
                            .collect(Collectors.joining(". "));
                    return parts.strip();
                })
                .filter(title -> !title.isEmpty());
    }

    private List<String> authorsOf(MarcRecord marcRecord) {
        List<String> mainAuthors = marcRecord.fields("100").stream()
                .flatMap(field -> field.first("a").stream())
                .map(personNames::natural)
                .toList();
        List<String> coauthors = marcRecord.fields("700").stream()
                .filter(field -> field.first("t").isEmpty())
                .filter(field -> field.all("e").stream()
                        .anyMatch(role -> AUTHOR_ROLES.contains(cleaned(role).toLowerCase(Locale.ROOT))))
                .flatMap(field -> field.first("a").stream())
                .map(personNames::natural)
                .toList();
        return Stream.concat(mainAuthors.stream(), coauthors.stream()).toList();
    }

    private Optional<String> publisherOf(MarcRecord marcRecord) {
        return Stream.of("264", "260")
                .flatMap(tag -> marcRecord.fields(tag).stream())
                .flatMap(field -> field.first("b").stream())
                .map(this::cleaned)
                .filter(publisher -> !publisher.isEmpty())
                .findFirst();
    }

    private Optional<Integer> yearOf(MarcRecord marcRecord) {
        Optional<Integer> fromControl = marcRecord
                .control("008")
                .filter(control -> control.length() >= YEAR_END)
                .map(control -> control.substring(YEAR_START, YEAR_END))
                .filter(year -> year.matches("\\d{4}"))
                .map(Integer::valueOf);
        if (fromControl.isPresent()) {
            return fromControl;
        }
        return Stream.of("264", "260")
                .flatMap(tag -> marcRecord.fields(tag).stream())
                .flatMap(field -> field.first("c").stream())
                .flatMap(date -> firstNumber(YEAR, date).stream())
                .findFirst();
    }

    private Optional<Integer> pagesOf(String extent) {
        Matcher matcher = PAGES.matcher(extent);
        return matcher.find() ? Optional.of(Integer.valueOf(matcher.group(1))) : Optional.empty();
    }

    private Optional<String> languageOf(MarcRecord marcRecord) {
        Optional<String> fromField = marcRecord.field("041").flatMap(field -> field.first("a"));
        Optional<String> code = fromField.isPresent()
                ? fromField
                : marcRecord
                        .control("008")
                        .filter(control -> control.length() >= LANGUAGE_END)
                        .map(control -> control.substring(LANGUAGE_START, LANGUAGE_END));
        return code.flatMap(languageCodes::twoLetterCodeOf);
    }

    private Optional<Binding> bindingOf(MarcField isbnField) {
        String qualifiers = String.join(" ", isbnField.all("q")).toLowerCase(Locale.ROOT);
        if (qualifiers.contains("twarda")) {
            return Optional.of(Binding.HARDCOVER);
        }
        if (qualifiers.contains("miękka") || qualifiers.contains("broszura")) {
            return Optional.of(Binding.PAPERBACK);
        }
        return Optional.empty();
    }

    private Optional<FoundSeries> seriesOf(MarcRecord marcRecord) {
        return marcRecord.field("490").flatMap(field -> field.first("a")
                .map(name -> cleaned(name.replaceAll(AFTER_SLASH, "")))
                .filter(name -> !name.isEmpty())
                .map(name -> new FoundSeries(
                        name,
                        field.first("v")
                                .flatMap(volume -> firstNumber(NUMBER, volume))
                                .orElse(null))));
    }

    private Optional<Integer> firstNumber(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Optional.of(Integer.valueOf(matcher.group(1))) : Optional.empty();
    }

    private String cleaned(String text) {
        String trimmed = text.replaceAll(EDGE_PUNCTUATION, "").strip();
        if (trimmed.endsWith(DOT) && !trimmed.endsWith(ELLIPSIS)) {
            String withoutDot = trimmed.substring(0, trimmed.length() - DOT.length());
            return withoutDot.replaceAll(EDGE_PUNCTUATION, "").strip();
        }
        return trimmed;
    }
}
