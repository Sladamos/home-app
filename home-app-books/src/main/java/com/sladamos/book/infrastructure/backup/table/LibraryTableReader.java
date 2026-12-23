package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.BackedUpBook;
import com.sladamos.book.application.backup.BackedUpLibrary;
import com.sladamos.book.application.backup.BookPart;
import com.sladamos.book.application.backup.ReadingHistory;
import com.sladamos.book.application.text.WordKeys;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocument;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocumentMapper;
import com.sladamos.book.infrastructure.backup.BackedUpSeriesDocument;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

@Component
public class LibraryTableReader {

    private static final int ROWS_SEARCHED_FOR_HEADER = 30;

    private static final int LEAST_KNOWN_HEADERS = 2;

    private static final String LIST_SEPARATOR = ";";

    private static final String GENRE_SEPARATOR = "[;,]";

    private static final String MULTICOLOURED = "#c4b5fd";

    private static final Set<String> MULTICOLOURED_KEYS = Set.of("kolorowy", "kolorowa", "multicolour", "multicolor");

    private static final Set<CopyStatus> STATUSES_WITH_PERSON =
            Set.of(CopyStatus.LENT_TO, CopyStatus.BORROWED_FROM, CopyStatus.RETURNED_TO_OWNER);

    private final TableWords tableWords;

    private final TableValues tableValues;

    private final SeriesCells seriesCells;

    private final BlankCells blankCells;

    private final WordKeys wordKeys;

    private final BackedUpBookDocumentMapper backedUpBookDocumentMapper;

    private final Clock clock;

    public LibraryTableReader(
            TableWords tableWords,
            TableValues tableValues,
            SeriesCells seriesCells,
            BlankCells blankCells,
            WordKeys wordKeys,
            BackedUpBookDocumentMapper backedUpBookDocumentMapper,
            Clock clock) {
        this.tableWords = tableWords;
        this.tableValues = tableValues;
        this.seriesCells = seriesCells;
        this.blankCells = blankCells;
        this.wordKeys = wordKeys;
        this.backedUpBookDocumentMapper = backedUpBookDocumentMapper;
        this.clock = clock;
    }

    public boolean hasLibraryHeader(List<List<String>> grid) {
        return headerIndexOf(grid).isPresent();
    }

    public BackedUpLibrary read(List<List<String>> grid) {
        int headerIndex = headerIndexOf(grid).orElseThrow(() -> new InvalidValueException("book.backup.format"));
        Map<Integer, LibraryColumn> columns = columnsOf(grid.get(headerIndex));
        List<TableRow> rows = IntStream.range(headerIndex + 1, grid.size())
                .mapToObj(index -> rowOf(new NumberedCells(index + 1, grid.get(index)), columns))
                .filter(row -> row.text(LibraryColumn.TITLE).isPresent())
                .toList();
        Map<String, UUID> seriesIds = new LinkedHashMap<>();
        List<BackedUpBookDocument> documents =
                rows.stream().map(row -> documentOf(row, seriesIds)).toList();
        List<Series> series = seriesOf(seriesIds, documents);
        List<BackedUpBook> books = IntStream.range(0, rows.size())
                .mapToObj(index -> bookOf(rows.get(index), documents.get(index)))
                .toList();
        return new BackedUpLibrary(series, books, false, new ReadingHistory());
    }

    private BackedUpBook bookOf(TableRow row, BackedUpBookDocument document) {
        BookSnapshot snapshot = backedUpBookDocumentMapper.toSnapshot(document);
        Set<BookPart> blankParts = blankCells.blankIn(row, document);
        return new BackedUpBook(snapshot, null, blankParts);
    }

    private Optional<Integer> headerIndexOf(List<List<String>> grid) {
        return IntStream.range(0, Math.min(ROWS_SEARCHED_FOR_HEADER, grid.size()))
                .filter(index -> isHeader(grid.get(index)))
                .boxed()
                .findFirst();
    }

    private boolean isHeader(List<String> row) {
        Set<LibraryColumn> known = new LinkedHashSet<>(columnsOf(row).values());
        return known.contains(LibraryColumn.TITLE) && known.size() >= LEAST_KNOWN_HEADERS;
    }

    private Map<Integer, LibraryColumn> columnsOf(List<String> header) {
        Map<Integer, LibraryColumn> columns = new HashMap<>();
        Set<LibraryColumn> taken = new LinkedHashSet<>();
        for (int index = 0; index < header.size(); index++) {
            Optional<LibraryColumn> column =
                    Optional.ofNullable(header.get(index)).flatMap(tableWords::columnOf);
            if (column.isPresent() && taken.add(column.get())) {
                columns.put(index, column.get());
            }
        }
        return columns;
    }

    private TableRow rowOf(NumberedCells numberedCells, Map<Integer, LibraryColumn> columns) {
        List<String> cells = numberedCells.cells();
        Map<LibraryColumn, String> values = new HashMap<>();
        columns.forEach((index, column) -> {
            if (index < cells.size() && cells.get(index) != null) {
                values.put(column, cells.get(index));
            }
        });
        return new TableRow(numberedCells.number(), values);
    }

    private BackedUpBookDocument documentOf(TableRow row, Map<String, UUID> seriesIds) {
        String title = row.text(LibraryColumn.TITLE).orElseThrow();
        Optional<String> authorsCell = row.text(LibraryColumn.AUTHORS);
        Authorship authorship = authorsCell
                .flatMap(text -> tableWords.authorships().valueOf(text))
                .orElse(authorsCell.isPresent() ? Authorship.NAMED : Authorship.UNKNOWN);
        List<String> authors = authorship == Authorship.NAMED ? listOf(authorsCell) : List.of();
        Optional<PublicationDate> publication =
                row.text(LibraryColumn.PUBLISHED).flatMap(tableValues::publicationOf);
        Optional<Volume> volume = volumeOf(row);
        Optional<SeriesCell> series = seriesCells.seriesOf(row);
        series.ifPresent(cell -> seriesIds.computeIfAbsent(cell.name(), this::seriesIdOf));
        CopyStatus copyStatus = copyStatusOf(row);
        ReadingStatus readingStatus = row.text(LibraryColumn.READING)
                .flatMap(text -> tableWords.readingStatuses().valueOf(text))
                .orElse(ReadingStatus.NOT_READ);
        return new BackedUpBookDocument(
                idOf(row, title),
                title,
                authorship,
                authors,
                genresOf(row.text(LibraryColumn.GENRES)),
                row.text(LibraryColumn.ISBN)
                        .flatMap(text -> tableValues.valid(() -> new Isbn(text)))
                        .map(Isbn::value)
                        .orElse(null),
                row.text(LibraryColumn.DESCRIPTION).orElse(null),
                row.text(LibraryColumn.PUBLISHER).orElse(null),
                publication.map(PublicationDate::year).orElse(null),
                publication.flatMap(PublicationDate::exactDay).orElse(null),
                row.text(LibraryColumn.BINDING)
                        .flatMap(text -> tableWords.bindings().valueOf(text))
                        .orElse(null),
                row.text(LibraryColumn.LANGUAGE)
                        .flatMap(tableWords::languageCodeOf)
                        .orElse(null),
                row.text(LibraryColumn.PAGES)
                        .flatMap(tableValues::wholeNumberOf)
                        .filter(pages -> pages > 0)
                        .orElse(null),
                row.text(LibraryColumn.FILM_COVER).map(tableWords::isYes).orElse(false),
                row.text(LibraryColumn.RATING)
                        .flatMap(tableValues::wholeNumberOf)
                        .flatMap(rating -> tableValues.valid(() -> new Rating(rating)))
                        .map(Rating::value)
                        .orElse(null),
                row.text(LibraryColumn.FAVORITE).map(tableWords::isYes).orElse(false),
                row.text(LibraryColumn.COLOR).flatMap(this::colorOf).orElse(null),
                series.map(cell -> seriesIds.get(cell.name())).orElse(null),
                series.map(SeriesCell::slot).orElse(null),
                series.map(SeriesCell::part).orElse(null),
                null,
                volume.map(Volume::number).orElse(null),
                volume.map(Volume::count).orElse(null),
                copyStatus,
                STATUSES_WITH_PERSON.contains(copyStatus)
                        ? row.text(LibraryColumn.PERSON).orElseThrow()
                        : null,
                STATUSES_WITH_PERSON.contains(copyStatus)
                        ? Optional.ofNullable(pastDayOf(row, LibraryColumn.SINCE))
                                .orElse(LocalDate.now(clock))
                        : null,
                readingStatus,
                readingStatus == ReadingStatus.FINISHED ? pastDayOf(row, LibraryColumn.READ_ON) : null,
                null,
                null);
    }

    private UUID idOf(TableRow row, String title) {
        Optional<UUID> written = row.text(LibraryColumn.ID).flatMap(this::uuidOf);
        if (written.isPresent()) {
            return written.get();
        }
        String number = row.text(LibraryColumn.NUMBER).orElse(String.valueOf(row.number()));
        String seed = "row/" + number + "/" + wordKeys.keyOf(title);
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    private UUID seriesIdOf(String name) {
        String seed = "series/" + wordKeys.keyOf(name);
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    private Optional<UUID> uuidOf(String text) {
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private List<String> genresOf(Optional<String> cell) {
        return partsOf(cell, GENRE_SEPARATOR);
    }

    private List<String> listOf(Optional<String> cell) {
        return partsOf(cell, LIST_SEPARATOR);
    }

    private List<String> partsOf(Optional<String> cell, String separator) {
        return cell.stream()
                .flatMap(text -> Arrays.stream(text.split(separator)))
                .map(String::strip)
                .filter(part -> !part.isEmpty())
                .distinct()
                .toList();
    }

    private Optional<Volume> volumeOf(TableRow row) {
        Optional<Integer> number = row.text(LibraryColumn.VOLUME).flatMap(tableValues::wholeNumberOf);
        Optional<Integer> count = row.text(LibraryColumn.VOLUMES).flatMap(tableValues::wholeNumberOf);
        if (number.isEmpty() || count.isEmpty()) {
            return Optional.empty();
        }
        return tableValues.valid(() -> new Volume(number.get(), count.get()));
    }

    private CopyStatus copyStatusOf(TableRow row) {
        CopyStatus written = row.text(LibraryColumn.COPY)
                .flatMap(text -> tableWords.copyStatuses().valueOf(text))
                .orElse(CopyStatus.ON_SHELF);
        boolean personMissing = row.text(LibraryColumn.PERSON).isEmpty();
        return STATUSES_WITH_PERSON.contains(written) && personMissing ? CopyStatus.ON_SHELF : written;
    }

    private LocalDate pastDayOf(TableRow row, LibraryColumn column) {
        LocalDate today = LocalDate.now(clock);
        return row.text(column)
                .flatMap(tableValues::dayOf)
                .filter(day -> !day.isAfter(today))
                .orElse(null);
    }

    private Optional<String> colorOf(String text) {
        String first = text.split("[,/;]")[0].strip();
        if (MULTICOLOURED_KEYS.contains(wordKeys.keyOf(first))) {
            return Optional.of(MULTICOLOURED);
        }
        Optional<String> named = tableWords.paletteColors().valueOf(first).map(PaletteColor::hex);
        if (named.isPresent()) {
            return named;
        }
        return tableValues.valid(() -> new CoverColor(first)).map(CoverColor::value);
    }

    private List<Series> seriesOf(Map<String, UUID> seriesIds, List<BackedUpBookDocument> documents) {
        List<Series> series = new ArrayList<>();
        seriesIds.forEach((name, id) -> {
            List<String> sharedGenres = sharedGenresOf(id, documents);
            BackedUpSeriesDocument document = new BackedUpSeriesDocument(id, name, sharedGenres);
            series.add(backedUpBookDocumentMapper.toSeries(document));
        });
        return series;
    }

    private List<String> sharedGenresOf(UUID seriesId, List<BackedUpBookDocument> documents) {
        List<List<String>> genres = documents.stream()
                .filter(document -> seriesId.equals(document.seriesId()))
                .map(BackedUpBookDocument::genres)
                .toList();
        List<String> shared = new ArrayList<>(genres.getFirst());
        genres.forEach(shared::retainAll);
        return shared;
    }

    private record NumberedCells(int number, List<String> cells) {}
}
