package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundEditionBuilder;
import com.sladamos.book.application.lookup.FoundSeries;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.Isbn;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class MarcEditionReader {

    private static final Pattern PAGES = Pattern.compile("(\\d+)(?:\\s*,\\s*\\[\\d+])?\\s*(?:s\\.|str|p\\.|pages)");

    private static final Pattern YEAR = Pattern.compile("(\\d{4})");

    private static final Pattern NUMBER = Pattern.compile("(\\d+)");

    private static final String EDGE_PUNCTUATION = "^[\\s.,;:/\\[]+|[\\s,;:/=\\]]+$";

    private static final String ELLIPSIS = "...";

    private static final String DOT = ".";

    private static final String AFTER_SLASH = "\\s*/.*$";

    private static final String QUOTES = "[\"„”“«»]";

    private static final String PUBLISHING_HOUSE_SHORT = "(?iu)\\b(?:wydaw|wydawn|wyd)\\.(?=\\s|$)";

    private static final String PUBLISHING_HOUSE = "Wydawnictwo";

    private static final int YEAR_START = 7;

    private static final int YEAR_END = 11;

    private static final int LANGUAGE_START = 35;

    private static final int LANGUAGE_END = 38;

    private static final String ORIGINAL_TITLE_NOTE = "tytuł oryginału";

    private static final List<String> AUTHOR_ROLES = List.of("autor", "współautor", "author");

    private static final List<String> HARDCOVER_WORDS = List.of("twarda", "hardcover", "hardback", "hbk");

    private static final List<String> PAPERBACK_WORDS = List.of("miękka", "broszura", "paperback", "pbk");

    private final PersonNames personNames;

    private final LanguageCodes languageCodes;

    private final VolumeNumbers volumeNumbers;
    private final SeriesNumbering seriesNumbering;

    public MarcEditionReader(
            PersonNames personNames,
            LanguageCodes languageCodes,
            VolumeNumbers volumeNumbers,
            SeriesNumbering seriesNumbering) {
        this.seriesNumbering = seriesNumbering;
        this.personNames = personNames;
        this.languageCodes = languageCodes;
        this.volumeNumbers = volumeNumbers;
    }

    public Optional<MarcRecord> recordOf(List<MarcRecord> marcRecords, Isbn isbn) {
        return marcRecords.stream()
                .filter(marcRecord -> isbnFieldOf(marcRecord, isbn).isPresent())
                .findFirst();
    }

    public Optional<MarcRecord> translationOf(List<MarcRecord> marcRecords, Isbn isbn) {
        return marcRecords.stream()
                .filter(marcRecord -> originalIsbnFieldOf(marcRecord, isbn).isPresent())
                .filter(marcRecord -> originalTitleOf(marcRecord).isPresent())
                .findFirst();
    }

    public FoundEditionBuilder originalEditionOf(MarcRecord translation) {
        FoundEditionBuilder builder = new FoundEditionBuilder();
        originalTitleOf(translation).ifPresent(builder::title);
        translation.fields("100").stream()
                .flatMap(field -> field.first("a").stream())
                .map(personNames::natural)
                .forEach(builder::author);
        translation
                .field("041")
                .flatMap(field -> field.first("h"))
                .flatMap(languageCodes::twoLetterCodeOf)
                .ifPresent(builder::language);
        return builder;
    }

    public FoundEditionBuilder editionOf(MarcRecord marcRecord, Isbn isbn) {
        FoundEditionBuilder builder = new FoundEditionBuilder();
        titleOf(marcRecord).ifPresent(builder::title);
        volumeOf(marcRecord).ifPresent(builder::volume);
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
        marcRecord
                .field("520")
                .flatMap(field -> field.first("a"))
                .map(String::strip)
                .ifPresent(builder::description);
        return builder;
    }

    public List<String> writtenIsbnsOf(MarcRecord marcRecord) {
        return marcRecord.fields("020").stream()
                .flatMap(field -> field.first("a").stream())
                .toList();
    }

    public List<String> genreTermsOf(MarcRecord marcRecord) {
        return marcRecord.fields("655").stream()
                .flatMap(field -> field.first("a").stream())
                .map(this::cleaned)
                .filter(term -> !term.isEmpty())
                .distinct()
                .toList();
    }

    private Optional<MarcField> originalIsbnFieldOf(MarcRecord marcRecord, Isbn isbn) {
        return marcRecord.fields("020").stream()
                .filter(field -> field.first("z")
                        .map(value -> digitsOf(value).equals(isbn.digits()))
                        .orElse(false))
                .findFirst();
    }

    private Optional<String> originalTitleOf(MarcRecord marcRecord) {
        return marcRecord.fields("246").stream()
                .filter(field -> field.first("i")
                        .map(note -> note.toLowerCase(Locale.ROOT).startsWith(ORIGINAL_TITLE_NOTE))
                        .orElse(false))
                .flatMap(field -> field.first("a").stream())
                .map(this::cleaned)
                .filter(title -> !title.isEmpty())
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

    private Optional<Integer> volumeOf(MarcRecord marcRecord) {
        return marcRecord.field("245").stream()
                .flatMap(field -> field.all("n").stream())
                .flatMap(part -> volumeNumbers.volumeOf(part).stream())
                .findFirst();
    }

    private boolean isTitlePart(Map.Entry<String, String> subfield) {
        if (subfield.getKey().equals("n")) {
            return volumeNumbers.volumeOf(subfield.getValue()).isEmpty();
        }
        return List.of("a", "p").contains(subfield.getKey());
    }

    private Optional<String> titleOf(MarcRecord marcRecord) {
        return marcRecord
                .field("245")
                .map(field -> {
                    String parts = field.subfields().stream()
                            .filter(this::isTitlePart)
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
                .map(this::publisherName)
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
        if (HARDCOVER_WORDS.stream().anyMatch(qualifiers::contains)) {
            return Optional.of(Binding.HARDCOVER);
        }
        if (PAPERBACK_WORDS.stream().anyMatch(qualifiers::contains)) {
            return Optional.of(Binding.PAPERBACK);
        }
        return Optional.empty();
    }

    private Optional<FoundSeries> seriesOf(MarcRecord marcRecord) {
        return marcRecord.field("490").flatMap(field -> field.first("a")
                .map(name -> cleaned(name.replaceAll(AFTER_SLASH, "")))
                .filter(name -> !name.isEmpty())
                .map(name -> seriesNumbering.seriesOf(
                        name,
                        field.first("v")
                                .flatMap(volume -> firstNumber(NUMBER, volume))
                                .orElse(null))));
    }

    private Optional<Integer> firstNumber(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Optional.of(Integer.valueOf(matcher.group(1))) : Optional.empty();
    }

    private String publisherName(String text) {
        String withoutQuotes = text.replaceAll(QUOTES, "");
        String expanded = withoutQuotes.replaceAll(PUBLISHING_HOUSE_SHORT, PUBLISHING_HOUSE);
        return cleaned(expanded);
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
