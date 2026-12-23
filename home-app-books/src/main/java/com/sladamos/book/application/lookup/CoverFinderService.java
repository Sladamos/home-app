package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Isbn;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.springframework.stereotype.Service;

@Service
public class CoverFinderService {

    public static final String PUBLISHER_COVER = "publisher";

    public static final String LIBRARY_COVER = "library";

    private static final String OTHER_EDITION_PREFIX = "other-";

    private static final int MAX_OTHER_EDITIONS = 6;

    private static final Duration WAIT = Duration.ofSeconds(6);

    private final CoverSource coverSource;

    private final LinkedCovers linkedCovers;

    private final List<OtherEditionCovers> otherEditionCovers;

    private final BoundedWaitService boundedWaitService;

    private final Clock clock;

    public CoverFinderService(
            CoverSource coverSource,
            LinkedCovers linkedCovers,
            List<OtherEditionCovers> otherEditionCovers,
            BoundedWaitService boundedWaitService,
            Clock clock) {
        this.coverSource = coverSource;
        this.linkedCovers = linkedCovers;
        this.otherEditionCovers = List.copyOf(otherEditionCovers);
        this.boundedWaitService = boundedWaitService;
        this.clock = clock;
    }

    public FoundCovers find(CoverSearch coverSearch) {
        Isbn isbn = coverSearch.isbn();
        EditionTitle editionTitle = coverSearch.editionTitle();
        Optional<String> link = coverSearch.editions().stream()
                .map(found -> found.edition().coverLink())
                .filter(Objects::nonNull)
                .findFirst();
        Instant deadline = clock.instant().plus(WAIT);
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            Future<Optional<FoundCover>> publisherCover = executor.submit(() -> link.flatMap(linkedCovers::download));
            Future<Optional<FoundCover>> libraryCover = executor.submit(() -> coverSource.coverOf(isbn));
            List<Future<List<String>>> otherEditions = otherEditionCovers.stream()
                    .map(covers -> executor.submit(
                            () -> editionTitle.title().isBlank() ? List.<String>of() : covers.coverIdsOf(editionTitle)))
                    .toList();
            Map<String, FoundCover> images = new HashMap<>();
            boundedWaitService
                    .resultOf(
                            new PendingResult<>(publisherCover, deadline),
                            new WaitFallback<>("Publisher cover", Optional.empty()))
                    .ifPresent(cover -> images.put(PUBLISHER_COVER, cover));
            boundedWaitService
                    .resultOf(
                            new PendingResult<>(libraryCover, deadline),
                            new WaitFallback<>("Open Library cover", Optional.empty()))
                    .ifPresent(cover -> images.put(LIBRARY_COVER, cover));
            List<List<String>> otherIds = otherEditions.stream()
                    .map(future -> boundedWaitService.resultOf(
                            new PendingResult<>(future, deadline),
                            new WaitFallback<>("Covers of other editions", List.<String>of())))
                    .toList();
            return new FoundCovers(optionsOf(images, otherIds), images);
        } finally {
            executor.shutdownNow();
        }
    }

    public boolean isOtherEdition(String key) {
        return coversKnowing(key).isPresent();
    }

    public Optional<FoundCover> otherEditionCover(String key) {
        return coversKnowing(key).flatMap(covers -> covers.coverOf(key.substring(OTHER_EDITION_PREFIX.length())));
    }

    private Optional<OtherEditionCovers> coversKnowing(String key) {
        if (!key.startsWith(OTHER_EDITION_PREFIX)) {
            return Optional.empty();
        }
        String coverId = key.substring(OTHER_EDITION_PREFIX.length());
        return otherEditionCovers.stream()
                .filter(covers -> covers.knows(coverId))
                .findFirst();
    }

    private List<String> interleaved(List<List<String>> idsBySource) {
        List<String> ids = new ArrayList<>();
        int longest = idsBySource.stream().mapToInt(List::size).max().orElse(0);
        for (int index = 0; index < longest; index++) {
            for (List<String> sourceIds : idsBySource) {
                if (index < sourceIds.size()) {
                    ids.add(sourceIds.get(index));
                }
            }
        }
        return ids;
    }

    private List<CoverOption> optionsOf(Map<String, FoundCover> images, List<List<String>> otherIds) {
        List<CoverOption> options = new ArrayList<>();
        if (images.containsKey(PUBLISHER_COVER)) {
            options.add(new CoverOption(PUBLISHER_COVER, false));
        }
        if (images.containsKey(LIBRARY_COVER)) {
            options.add(new CoverOption(LIBRARY_COVER, false));
        }
        interleaved(otherIds).stream()
                .distinct()
                .limit(MAX_OTHER_EDITIONS)
                .forEach(id -> options.add(new CoverOption(OTHER_EDITION_PREFIX + id, true)));
        return options;
    }
}
