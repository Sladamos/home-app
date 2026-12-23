package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Isbn;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BookLookupService {

    private static final Logger LOG = LoggerFactory.getLogger(BookLookupService.class);

    private static final Duration SOURCES_WAIT = Duration.ofSeconds(6);

    private static final Duration COMPLETE_REMEMBERED_FOR = Duration.ofMinutes(15);

    private static final Duration INCOMPLETE_REMEMBERED_FOR = Duration.ofMinutes(3);

    private static final int MAX_REMEMBERED = 200;

    private final List<BookDataSource> bookDataSources;

    private final CoverFinderService coverFinderService;

    private final EditionMergerService editionMergerService;

    private final BoundedWaitService boundedWaitService;

    private final Clock clock;

    private final Map<String, RememberedLookup> rememberedLookups = new ConcurrentHashMap<>();

    private final Map<String, FoundCover> otherEditionCovers = new ConcurrentHashMap<>();

    public BookLookupService(
            List<BookDataSource> bookDataSources,
            CoverFinderService coverFinderService,
            EditionMergerService editionMergerService,
            BoundedWaitService boundedWaitService,
            Clock clock) {
        this.bookDataSources = bookDataSources.stream()
                .sorted(Comparator.comparing(BookDataSource::source))
                .toList();
        this.coverFinderService = coverFinderService;
        this.editionMergerService = editionMergerService;
        this.boundedWaitService = boundedWaitService;
        this.clock = clock;
    }

    public BookLookup lookUp(Isbn isbn) {
        RememberedLookup remembered = rememberedOrFresh(isbn);
        return remembered.lookup();
    }

    public Optional<FoundCover> coverOf(Isbn isbn, String key) {
        if (coverFinderService.isOtherEdition(key)) {
            return otherEditionCover(key);
        }
        RememberedLookup remembered = rememberedOrFresh(isbn);
        return Optional.ofNullable(remembered.covers().get(key));
    }

    private Optional<FoundCover> otherEditionCover(String key) {
        FoundCover known = otherEditionCovers.get(key);
        if (known != null) {
            return Optional.of(known);
        }
        Optional<FoundCover> cover = coverFinderService.otherEditionCover(key);
        cover.ifPresent(found -> {
            if (otherEditionCovers.size() >= MAX_REMEMBERED) {
                otherEditionCovers.clear();
            }
            otherEditionCovers.put(key, found);
        });
        return cover;
    }

    private RememberedLookup rememberedOrFresh(Isbn isbn) {
        Instant now = clock.instant();
        RememberedLookup remembered = rememberedLookups.get(isbn.digits());
        if (remembered != null && now.isBefore(remembered.until())) {
            return remembered;
        }
        RememberedLookup fresh = freshLookup(isbn, now);
        if (fresh.lookup().found()) {
            remember(isbn, fresh);
        }
        return fresh;
    }

    private void remember(Isbn isbn, RememberedLookup lookup) {
        Instant now = clock.instant();
        rememberedLookups.values().removeIf(old -> !now.isBefore(old.until()));
        if (rememberedLookups.size() >= MAX_REMEMBERED) {
            rememberedLookups.clear();
        }
        rememberedLookups.put(isbn.digits(), lookup);
    }

    private RememberedLookup freshLookup(Isbn isbn, Instant now) {
        List<SourceAnswer> answers = answersOf(isbn, now.plus(SOURCES_WAIT));
        List<SourceEdition> editions = answers.stream()
                .flatMap(
                        answer -> answer.edition().map(edition -> new SourceEdition(answer.source(), edition)).stream())
                .toList();
        List<SourceResult> results = answers.stream()
                .map(answer -> new SourceResult(answer.source(), answer.status()))
                .toList();
        FoundCovers covers = editions.isEmpty()
                ? new FoundCovers(List.of(), Map.of())
                : coverFinderService.find(new CoverSearch(isbn, editions, editionMergerService.titleOf(editions)));
        EditionProposal proposal = editionMergerService.merge(editions, covers.options());
        BookLookup lookup = new BookLookup(results, proposal);
        Duration rememberedFor = lookup.complete() ? COMPLETE_REMEMBERED_FOR : INCOMPLETE_REMEMBERED_FOR;
        return new RememberedLookup(lookup, covers.images(), clock.instant().plus(rememberedFor));
    }

    private List<SourceAnswer> answersOf(Isbn isbn, Instant deadline) {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            List<Future<SourceAnswer>> futureAnswers = bookDataSources.stream()
                    .map(bookDataSource -> executor.submit(() -> answerOf(bookDataSource, isbn)))
                    .toList();
            return bookDataSources.stream()
                    .map(bookDataSource -> boundedWaitService.resultOf(
                            new PendingResult<>(futureAnswers.get(bookDataSources.indexOf(bookDataSource)), deadline),
                            new WaitFallback<>(
                                    "Looking up ISBN " + isbn.digits() + " in " + bookDataSource.source(),
                                    new SourceAnswer(bookDataSource.source(), LookupStatus.FAILED, Optional.empty()))))
                    .toList();
        } finally {
            executor.shutdownNow();
        }
    }

    private SourceAnswer answerOf(BookDataSource bookDataSource, Isbn isbn) {
        try {
            Optional<FoundEdition> edition = bookDataSource.find(isbn);
            LookupStatus status = edition.isPresent() ? LookupStatus.FOUND : LookupStatus.NOT_FOUND;
            return new SourceAnswer(bookDataSource.source(), status, edition);
        } catch (RuntimeException exception) {
            LOG.warn(
                    "Looking up ISBN {} in {} failed: {}",
                    isbn.digits(),
                    bookDataSource.source(),
                    exception.toString());
            return new SourceAnswer(bookDataSource.source(), LookupStatus.FAILED, Optional.empty());
        }
    }
}
