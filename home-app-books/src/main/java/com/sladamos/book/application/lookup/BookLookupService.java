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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BookLookupService {

    private static final Logger LOG = LoggerFactory.getLogger(BookLookupService.class);

    private static final Duration REMEMBERED_FOR = Duration.ofMinutes(15);

    private static final int MAX_REMEMBERED = 200;

    private final List<BookDataSource> bookDataSources;

    private final CoverSource coverSource;

    private final EditionMerger editionMerger;

    private final Clock clock;

    private final Map<String, RememberedLookup> rememberedLookups = new ConcurrentHashMap<>();

    public BookLookupService(
            List<BookDataSource> bookDataSources, CoverSource coverSource, EditionMerger editionMerger, Clock clock) {
        this.bookDataSources = bookDataSources.stream()
                .sorted(Comparator.comparing(BookDataSource::source))
                .toList();
        this.coverSource = coverSource;
        this.editionMerger = editionMerger;
        this.clock = clock;
    }

    public BookLookup lookUp(Isbn isbn) {
        RememberedLookup remembered = rememberedOrFresh(isbn);
        return remembered.lookup();
    }

    public Optional<FoundCover> coverOf(Isbn isbn) {
        RememberedLookup remembered = rememberedOrFresh(isbn);
        return remembered.cover();
    }

    private RememberedLookup rememberedOrFresh(Isbn isbn) {
        Instant now = clock.instant();
        RememberedLookup remembered = rememberedLookups.get(isbn.digits());
        if (remembered != null && now.isBefore(remembered.until())) {
            return remembered;
        }
        RememberedLookup fresh = freshLookup(isbn, now.plus(REMEMBERED_FOR));
        if (fresh.lookup().found() && fresh.lookup().complete()) {
            remember(isbn, fresh, now);
        }
        return fresh;
    }

    private void remember(Isbn isbn, RememberedLookup lookup, Instant now) {
        rememberedLookups.values().removeIf(old -> !now.isBefore(old.until()));
        if (rememberedLookups.size() >= MAX_REMEMBERED) {
            rememberedLookups.clear();
        }
        rememberedLookups.put(isbn.digits(), lookup);
    }

    private RememberedLookup freshLookup(Isbn isbn, Instant until) {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<SourceAnswer>> futureAnswers = bookDataSources.stream()
                    .map(bookDataSource -> executor.submit(() -> answerOf(bookDataSource, isbn)))
                    .toList();
            Future<Optional<FoundCover>> futureCover = executor.submit(() -> foundCoverOf(isbn));
            List<SourceAnswer> answers =
                    futureAnswers.stream().map(this::answerFrom).toList();
            Optional<FoundCover> cover = coverFrom(futureCover);
            List<SourceEdition> editions = answers.stream()
                    .flatMap(answer ->
                            answer.edition().map(edition -> new SourceEdition(answer.source(), edition)).stream())
                    .toList();
            List<SourceResult> results = answers.stream()
                    .map(answer -> new SourceResult(answer.source(), answer.status()))
                    .toList();
            EditionProposal proposal = editionMerger.merge(editions, cover.isPresent());
            return new RememberedLookup(new BookLookup(results, proposal), cover, until);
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

    private Optional<FoundCover> foundCoverOf(Isbn isbn) {
        try {
            return coverSource.coverOf(isbn);
        } catch (RuntimeException exception) {
            LOG.warn("Looking up the cover of ISBN {} failed: {}", isbn.digits(), exception.toString());
            return Optional.empty();
        }
    }

    private SourceAnswer answerFrom(Future<SourceAnswer> futureAnswer) {
        try {
            return futureAnswer.get();
        } catch (ExecutionException exception) {
            throw new IllegalStateException(exception.getCause());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private Optional<FoundCover> coverFrom(Future<Optional<FoundCover>> futureCover) {
        try {
            return futureCover.get();
        } catch (ExecutionException exception) {
            throw new IllegalStateException(exception.getCause());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
