package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.CoverLook;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.application.query.SeriesPlacementView;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPosition;
import java.text.Collator;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class BookShelfService {

    private static final Locale POLISH = Locale.of("pl");

    private final BookQueries bookQueries;
    private final MissingDataCheck missingDataCheck = new MissingDataCheck();

    public BookShelfService(BookQueries bookQueries) {
        this.bookQueries = bookQueries;
    }

    public BookShelfPage page(BookShelfPageQuery query) {
        List<BookSummary> shelf = bookQueries.shelf();
        BookShelfFilter filter = query.filter();
        Comparator<BookSummary> order = filter.series() == null ? orderOf(query.sort()) : seriesOrder();
        List<BookSummary> filtered = shelf.stream()
                .filter(book -> belongsTo(book, filter.shelf()))
                .filter(book -> belongsTo(book, filter.reading()))
                .filter(book -> hasColor(book, filter.color()))
                .filter(book -> hasBinding(book, filter.binding()))
                .filter(book -> isWrittenIn(book, filter.language()))
                .filter(book -> isInSeries(book, filter.series()))
                .toList();
        List<BookSummary> matching =
                matchingText(filtered, filter).stream().sorted(order).toList();
        List<ShelfEntry> entries =
                filter.series() == null ? seriesStacks().entriesOf(matching, query.sort()) : booksOnly(matching);
        int totalBooks = matching.size();
        int totalPages = Math.ceilDiv(entries.size(), query.size());
        List<ShelfEntry> pageEntries = entries.stream()
                .skip((long) query.page() * query.size())
                .limit(query.size())
                .toList();
        return new BookShelfPage(pageEntries, query.page(), query.size(), totalBooks, totalPages);
    }

    public ShelfFilterOptions filterOptions() {
        List<BookSummary> shelf = bookQueries.shelf();
        Set<PaletteColor> shades = shelf.stream().map(this::shadeOf).collect(Collectors.toSet());
        List<PaletteColor> colors = Arrays.stream(PaletteColor.values())
                .filter(color -> shades.stream().anyMatch(shade -> shade.belongsTo(color)))
                .toList();
        Set<Binding> usedBindings = shelf.stream()
                .map(book -> book.details().edition().binding())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<Binding> bindings =
                Arrays.stream(Binding.values()).filter(usedBindings::contains).toList();
        return new ShelfFilterOptions(colors, bindings, languagesByUse(shelf));
    }

    private List<String> languagesByUse(List<BookSummary> shelf) {
        Map<String, Long> booksByLanguage = shelf.stream()
                .map(book -> book.details().edition().language())
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Comparator<Map.Entry<String, Long>> mostUsed =
                Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey());
        return booksByLanguage.entrySet().stream()
                .sorted(mostUsed)
                .map(Map.Entry::getKey)
                .toList();
    }

    private List<BookSummary> matchingText(List<BookSummary> books, BookShelfFilter filter) {
        String text = filter.text();
        if (text.isEmpty() || filter.series() != null) {
            return books.stream().filter(book -> matchesText(book, text)).toList();
        }
        Set<UUID> foundSeries = books.stream()
                .filter(book -> matchesText(book, text) || seriesNameMatches(book, text))
                .map(this::seriesIdOf)
                .flatMap(Optional::stream)
                .collect(Collectors.toSet());
        return books.stream()
                .filter(book -> matchesText(book, text)
                        || seriesIdOf(book).filter(foundSeries::contains).isPresent())
                .toList();
    }

    private Optional<UUID> seriesIdOf(BookSummary book) {
        return Optional.ofNullable(book.details().series()).map(SeriesPlacementView::id);
    }

    private boolean seriesNameMatches(BookSummary book, String text) {
        String wanted = text.toLowerCase(POLISH);
        return Optional.ofNullable(book.details().series())
                .map(series -> series.name().toLowerCase(POLISH).contains(wanted))
                .orElse(false);
    }

    private SeriesStacks seriesStacks() {
        return new SeriesStacks(seriesOrder(), Collator.getInstance(POLISH));
    }

    private List<ShelfEntry> booksOnly(List<BookSummary> books) {
        return books.stream().map(book -> new ShelfEntry(book, null)).toList();
    }

    public BookShelvesView shelves() {
        List<BookSummary> shelf = bookQueries.shelf();
        List<ShelfCount> counts = Arrays.stream(BookShelf.values())
                .map(bookShelf -> countOf(shelf, bookShelf))
                .toList();
        Comparator<BookSummary> byTitle = orderOf(BookShelfSort.TITLE);
        List<BookSummary> currentlyReading = shelf.stream()
                .filter(book -> belongsTo(book, ReadingShelf.READING))
                .sorted(byTitle)
                .toList();
        int trashedBooks = bookQueries.trash().size();
        List<IncompleteBook> incompleteBooks = shelf.stream()
                .sorted(byTitle)
                .map(book -> new IncompleteBook(
                        book.id(), book.title(), new CoverLook(book), missingDataCheck.missingIn(book)))
                .filter(book -> !book.missing().isEmpty())
                .toList();
        List<BookSummary> exceptWishlist = shelf.stream()
                .filter(book -> belongsTo(book, BookShelf.EXCEPT_WISHLIST))
                .toList();
        List<ReadingCount> readingCounts = List.of(
                readingCountOf(exceptWishlist, ReadingShelf.FINISHED),
                readingCountOf(exceptWishlist, ReadingShelf.NOT_FINISHED));
        return new BookShelvesView(counts, readingCounts, currentlyReading, trashedBooks, incompleteBooks);
    }

    public List<String> publishers() {
        Collator polishOrder = Collator.getInstance(POLISH);
        Map<String, List<String>> spellingsByName = bookQueries.shelf().stream()
                .map(book -> book.details().edition().publisher())
                .filter(publisher -> publisher != null && !publisher.isBlank())
                .map(String::strip)
                .collect(Collectors.groupingBy(publisher -> publisher.toLowerCase(POLISH)));
        Collection<List<String>> spellings = spellingsByName.values();
        return spellings.stream()
                .map(this::mostCommonSpelling)
                .sorted(polishOrder)
                .toList();
    }

    private String mostCommonSpelling(List<String> spellings) {
        Map<String, Long> uses =
                spellings.stream().collect(Collectors.groupingBy(spelling -> spelling, Collectors.counting()));
        Comparator<String> byUses = Comparator.comparing(uses::get);
        Comparator<String> byUsesThenName = byUses.reversed().thenComparing(Comparator.naturalOrder());
        Set<String> distinct = uses.keySet();
        return distinct.stream().min(byUsesThenName).orElseThrow();
    }

    private ReadingCount readingCountOf(List<BookSummary> books, ReadingShelf readingShelf) {
        long matching =
                books.stream().filter(book -> belongsTo(book, readingShelf)).count();
        return new ReadingCount(readingShelf, Math.toIntExact(matching));
    }

    private ShelfCount countOf(List<BookSummary> shelf, BookShelf bookShelf) {
        long books = shelf.stream().filter(book -> belongsTo(book, bookShelf)).count();
        return new ShelfCount(bookShelf, Math.toIntExact(books));
    }

    private boolean belongsTo(BookSummary book, BookShelf shelf) {
        CopyStatus copy = book.copy().status();
        return switch (shelf) {
            case ALL -> true;
            case ON_SHELF -> copy == CopyStatus.ON_SHELF;
            case LENT_TO -> copy == CopyStatus.LENT_TO;
            case BORROWED_FROM -> copy == CopyStatus.BORROWED_FROM;
            case RETURNED_TO_OWNER -> copy == CopyStatus.RETURNED_TO_OWNER;
            case WISHLIST -> copy == CopyStatus.WISHLIST;
            case EXCEPT_WISHLIST -> copy != CopyStatus.WISHLIST;
        };
    }

    private boolean belongsTo(BookSummary book, ReadingShelf shelf) {
        if (shelf == null) {
            return true;
        }
        ReadingStatus reading = book.reading().status();
        return switch (shelf) {
            case READING -> reading == ReadingStatus.READING;
            case FINISHED -> reading == ReadingStatus.FINISHED;
            case NOT_READ -> reading == ReadingStatus.NOT_READ;
            case NOT_FINISHED -> reading != ReadingStatus.FINISHED;
            case FAVORITE -> book.details().favorite();
        };
    }

    private boolean matchesText(BookSummary book, String text) {
        if (text.isEmpty()) {
            return true;
        }
        String wanted = text.toLowerCase(POLISH);
        boolean inTitle = book.title().toLowerCase(POLISH).contains(wanted);
        boolean inAuthors = book.authors().names().stream()
                .anyMatch(author -> author.toLowerCase(POLISH).contains(wanted));
        String publisher = book.details().edition().publisher();
        boolean inPublisher = publisher != null && publisher.toLowerCase(POLISH).contains(wanted);
        return inTitle || inAuthors || inPublisher;
    }

    private boolean hasColor(BookSummary book, PaletteColor color) {
        if (color == null) {
            return true;
        }
        return shadeOf(book).belongsTo(color);
    }

    private boolean hasBinding(BookSummary book, Binding binding) {
        return binding == null || binding == book.details().edition().binding();
    }

    private boolean isWrittenIn(BookSummary book, Language language) {
        return language == null
                || language.code().equals(book.details().edition().language());
    }

    private boolean isInSeries(BookSummary book, SeriesId series) {
        SeriesPlacementView placement = book.details().series();
        return series == null || (placement != null && series.value().equals(placement.id()));
    }

    private Comparator<BookSummary> seriesOrder() {
        Comparator<BookSummary> stable = orderOf(BookShelfSort.TITLE);
        return Comparator.comparingLong(this::seriesOrderKey)
                .thenComparingInt(this::volumeNumberOf)
                .thenComparing(stable);
    }

    private long seriesOrderKey(BookSummary book) {
        SeriesPlacementView placement = book.details().series();
        SeriesPosition position = new SeriesPosition(placement.slot(), placement.part(), placement.order());
        return position.orderKey();
    }

    private int volumeNumberOf(BookSummary book) {
        return Optional.ofNullable(book.details().edition().volumeNumber()).orElse(0);
    }

    private Comparator<BookSummary> orderOf(BookShelfSort sort) {
        Collator collator = Collator.getInstance(POLISH);
        Comparator<BookSummary> byTitle = Comparator.comparing(BookSummary::title, collator);
        Comparator<BookSummary> stable = byTitle.thenComparing(BookSummary::id);
        return switch (sort) {
            case TITLE -> stable;
            case AUTHOR ->
                Comparator.comparing(this::firstAuthor, Comparator.nullsLast(collator))
                        .thenComparing(stable);
            case RATING ->
                Comparator.comparing(this::ratingOf, Comparator.reverseOrder()).thenComparing(stable);
            case RECENTLY_ADDED ->
                Comparator.comparing(this::addedAt, Comparator.reverseOrder()).thenComparing(stable);
            case COLORS -> Comparator.comparing(this::shadeOf).thenComparing(stable);
        };
    }

    private String firstAuthor(BookSummary book) {
        return book.authors().names().stream().findFirst().orElse(null);
    }

    private PaletteColor shadeOf(BookSummary book) {
        CoverColor coverColor = new CoverColor(book.details().coverColor());
        return coverColor.shade();
    }

    private int ratingOf(BookSummary book) {
        return Optional.ofNullable(book.details().rating()).orElse(0);
    }

    private Instant addedAt(BookSummary book) {
        return Optional.ofNullable(book.times()).map(RecordTimes::createdAt).orElse(Instant.EPOCH);
    }
}
