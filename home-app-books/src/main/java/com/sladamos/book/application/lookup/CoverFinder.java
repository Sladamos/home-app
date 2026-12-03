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
public class CoverFinder {

    public static final String PUBLISHER_COVER = "publisher";

    public static final String LIBRARY_COVER = "library";

    private static final String OTHER_EDITION_PREFIX = "other-";

    private static final String COVER_ID = "\\d{1,12}";

    private static final int MAX_OTHER_EDITIONS = 3;

    private static final Duration WAIT = Duration.ofSeconds(6);

    private final CoverSource coverSource;

    private final LinkedCovers linkedCovers;

    private final OtherEditionCovers otherEditionCovers;

    private final BoundedWait boundedWait;

    private final Clock clock;

    public CoverFinder(
            CoverSource coverSource,
            LinkedCovers linkedCovers,
            OtherEditionCovers otherEditionCovers,
            BoundedWait boundedWait,
            Clock clock) {
        this.coverSource = coverSource;
        this.linkedCovers = linkedCovers;
        this.otherEditionCovers = otherEditionCovers;
        this.boundedWait = boundedWait;
        this.clock = clock;
    }

    public FoundCovers find(Isbn isbn, List<SourceEdition> editions, EditionTitle editionTitle) {
        Optional<String> link = editions.stream()
                .map(found -> found.edition().coverLink())
                .filter(Objects::nonNull)
                .findFirst();
        Instant deadline = clock.instant().plus(WAIT);
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            Future<Optional<FoundCover>> publisherCover = executor.submit(() -> link.flatMap(linkedCovers::download));
            Future<Optional<FoundCover>> libraryCover = executor.submit(() -> coverSource.coverOf(isbn));
            Future<List<String>> otherEditions = executor.submit(() ->
                    editionTitle.title().isBlank() ? List.<String>of() : otherEditionCovers.coverIdsOf(editionTitle));
            Map<String, FoundCover> images = new HashMap<>();
            boundedWait
                    .resultOf(publisherCover, deadline, new WaitFallback<>("Publisher cover", Optional.empty()))
                    .ifPresent(cover -> images.put(PUBLISHER_COVER, cover));
            boundedWait
                    .resultOf(libraryCover, deadline, new WaitFallback<>("Open Library cover", Optional.empty()))
                    .ifPresent(cover -> images.put(LIBRARY_COVER, cover));
            List<String> otherIds = boundedWait.resultOf(
                    otherEditions, deadline, new WaitFallback<>("Covers of other editions", List.of()));
            return new FoundCovers(optionsOf(images, otherIds), images);
        } finally {
            executor.shutdownNow();
        }
    }

    public boolean isOtherEdition(String key) {
        return key.startsWith(OTHER_EDITION_PREFIX)
                && key.substring(OTHER_EDITION_PREFIX.length()).matches(COVER_ID);
    }

    public Optional<FoundCover> otherEditionCover(String key) {
        return isOtherEdition(key)
                ? otherEditionCovers.coverOf(key.substring(OTHER_EDITION_PREFIX.length()))
                : Optional.empty();
    }

    private List<CoverOption> optionsOf(Map<String, FoundCover> images, List<String> otherIds) {
        List<CoverOption> options = new ArrayList<>();
        if (images.containsKey(PUBLISHER_COVER)) {
            options.add(new CoverOption(PUBLISHER_COVER, false));
        }
        if (images.containsKey(LIBRARY_COVER)) {
            options.add(new CoverOption(LIBRARY_COVER, false));
        }
        otherIds.stream()
                .distinct()
                .limit(MAX_OTHER_EDITIONS)
                .forEach(id -> options.add(new CoverOption(OTHER_EDITION_PREFIX + id, true)));
        return options;
    }
}
