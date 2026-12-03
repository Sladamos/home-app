package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.BackedUpBook;
import com.sladamos.book.application.backup.LibraryExport;
import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocument;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocumentMapper;
import java.text.Collator;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class LibraryTableWriter {

    private static final String LIST_SEPARATOR = "; ";

    private final TableWords tableWords;

    private final BackedUpBookDocumentMapper backedUpBookDocumentMapper;

    public LibraryTableWriter(TableWords tableWords, BackedUpBookDocumentMapper backedUpBookDocumentMapper) {
        this.tableWords = tableWords;
        this.backedUpBookDocumentMapper = backedUpBookDocumentMapper;
    }

    public List<List<String>> rowsOf(LibraryExport export) {
        TableLanguage language = export.language();
        Map<UUID, String> seriesNames = export.library().series().stream()
                .collect(Collectors.toMap(
                        series -> series.id().value(), series -> series.name().value()));
        List<String> header = Arrays.stream(LibraryColumn.values())
                .filter(column -> column != LibraryColumn.NUMBER)
                .map(column -> tableWords.headerOf(column, language))
                .toList();
        Collator collator = Collator.getInstance(Locale.forLanguageTag("pl"));
        Stream<List<String>> books = export.library().books().stream()
                .map(BackedUpBook::book)
                .filter(book -> book.trashedAt() == null)
                .map(book -> backedUpBookDocumentMapper.toDocument(book, null))
                .sorted(Comparator.comparing(BackedUpBookDocument::title, collator))
                .map(document -> rowOf(document, new RowContext(language, seriesNames)));
        return Stream.concat(Stream.of(header), books).toList();
    }

    private List<String> rowOf(BackedUpBookDocument book, RowContext context) {
        TableLanguage language = context.language();
        Map<LibraryColumn, Function<BackedUpBookDocument, String>> cells = Map.ofEntries(
                Map.entry(LibraryColumn.ID, document -> document.id().toString()),
                Map.entry(LibraryColumn.TITLE, BackedUpBookDocument::title),
                Map.entry(LibraryColumn.AUTHORS, document -> authorsOf(document, language)),
                Map.entry(LibraryColumn.GENRES, document -> String.join(LIST_SEPARATOR, document.genres())),
                Map.entry(
                        LibraryColumn.SERIES,
                        document -> textOf(context.seriesNames().get(document.seriesId()))),
                Map.entry(LibraryColumn.SERIES_PLACE, document -> Optional.ofNullable(document.seriesSlot())
                        .map(slot -> tableWords.seriesSlots().wordOf(slot, language))
                        .orElse("")),
                Map.entry(LibraryColumn.SERIES_PART, document -> textOf(document.seriesPart())),
                Map.entry(LibraryColumn.VOLUME, document -> textOf(document.volumeNumber())),
                Map.entry(LibraryColumn.VOLUMES, document -> textOf(document.volumeCount())),
                Map.entry(LibraryColumn.PUBLISHER, document -> textOf(document.publisher())),
                Map.entry(LibraryColumn.PUBLISHED, this::publishedOf),
                Map.entry(LibraryColumn.PAGES, document -> textOf(document.pageCount())),
                Map.entry(LibraryColumn.BINDING, document -> Optional.ofNullable(document.binding())
                        .map(binding -> tableWords.bindings().wordOf(binding, language))
                        .orElse("")),
                Map.entry(LibraryColumn.LANGUAGE, document -> Optional.ofNullable(document.language())
                        .map(code -> tableWords.languageName(code, language))
                        .orElse("")),
                Map.entry(LibraryColumn.ISBN, document -> textOf(document.isbn())),
                Map.entry(LibraryColumn.COLOR, document -> colorOf(document, language)),
                Map.entry(
                        LibraryColumn.FILM_COVER,
                        document -> Boolean.TRUE.equals(document.filmCover()) ? tableWords.yesNo(true, language) : ""),
                Map.entry(LibraryColumn.RATING, document -> textOf(document.rating())),
                Map.entry(
                        LibraryColumn.FAVORITE,
                        document -> document.favorite() ? tableWords.yesNo(true, language) : ""),
                Map.entry(
                        LibraryColumn.COPY,
                        document -> tableWords.copyStatuses().wordOf(document.copyStatus(), language)),
                Map.entry(LibraryColumn.PERSON, document -> textOf(document.copyPerson())),
                Map.entry(LibraryColumn.SINCE, document -> textOf(document.copySince())),
                Map.entry(
                        LibraryColumn.READING,
                        document -> tableWords.readingStatuses().wordOf(document.readingStatus(), language)),
                Map.entry(LibraryColumn.READ_ON, document -> textOf(document.readOn())),
                Map.entry(LibraryColumn.DESCRIPTION, document -> textOf(document.description())));
        return Arrays.stream(LibraryColumn.values())
                .filter(cells::containsKey)
                .map(column -> cells.get(column).apply(book))
                .toList();
    }

    private String authorsOf(BackedUpBookDocument document, TableLanguage language) {
        return switch (document.authorship()) {
            case NAMED -> String.join(LIST_SEPARATOR, document.authors());
            case UNKNOWN, COLLECTIVE -> tableWords.authorships().wordOf(document.authorship(), language);
        };
    }

    private String publishedOf(BackedUpBookDocument document) {
        if (document.publicationDate() != null) {
            return document.publicationDate().toString();
        }
        return textOf(document.publicationYear());
    }

    private String colorOf(BackedUpBookDocument document, TableLanguage language) {
        CoverColor color = new CoverColor(document.coverColor());
        PaletteColor shade = color.shade();
        boolean named = shade.hex().equals(color.value());
        return named ? tableWords.paletteColors().wordOf(shade, language) : color.value();
    }

    private String textOf(Object value) {
        return value == null ? "" : value.toString();
    }

    private record RowContext(TableLanguage language, Map<UUID, String> seriesNames) {}
}
