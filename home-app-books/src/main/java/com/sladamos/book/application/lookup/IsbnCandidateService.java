package com.sladamos.book.application.lookup;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class IsbnCandidateService {

    private static final Logger LOG = LoggerFactory.getLogger(IsbnCandidateService.class);

    private static final Duration SOURCES_WAIT = Duration.ofSeconds(8);

    private final List<IsbnCandidateSource> isbnCandidateSources;

    private final IsbnCandidateRanking isbnCandidateRanking;

    private final BoundedWaitService boundedWaitService;

    private final Clock clock;

    public IsbnCandidateService(
            List<IsbnCandidateSource> isbnCandidateSources,
            IsbnCandidateRanking isbnCandidateRanking,
            BoundedWaitService boundedWaitService,
            Clock clock) {
        this.isbnCandidateSources = isbnCandidateSources.stream()
                .sorted(Comparator.comparing(IsbnCandidateSource::source))
                .toList();
        this.isbnCandidateRanking = isbnCandidateRanking;
        this.boundedWaitService = boundedWaitService;
        this.clock = clock;
    }

    public IsbnCandidates candidatesFor(IsbnCandidatesQuery query) {
        Instant deadline = clock.instant().plus(SOURCES_WAIT);
        List<SourceCandidates> answers = answersOf(query, deadline);
        Map<String, FoundIsbnCandidate> byIsbn = new LinkedHashMap<>();
        answers.stream()
                .flatMap(answer -> answer.candidates().stream())
                .forEach(candidate -> byIsbn.putIfAbsent(candidate.isbn().digits(), candidate));
        List<FoundIsbnCandidate> found = List.copyOf(byIsbn.values());
        List<SourceResult> sources =
                answers.stream().map(SourceCandidates::result).toList();
        List<IsbnCandidate> ranked = isbnCandidateRanking.ranked(query, found);
        return new IsbnCandidates(sources, ranked);
    }

    private List<SourceCandidates> answersOf(IsbnCandidatesQuery query, Instant deadline) {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            List<Future<SourceCandidates>> futureAnswers = isbnCandidateSources.stream()
                    .map(source -> executor.submit(() -> answerOf(source, query)))
                    .toList();
            return isbnCandidateSources.stream()
                    .map(source -> boundedWaitService.resultOf(
                            new PendingResult<>(futureAnswers.get(isbnCandidateSources.indexOf(source)), deadline),
                            new WaitFallback<>(
                                    "Searching ISBN of \"" + query.title().value() + "\" in " + source.source(),
                                    failed(source))))
                    .toList();
        } finally {
            executor.shutdownNow();
        }
    }

    private SourceCandidates answerOf(IsbnCandidateSource source, IsbnCandidatesQuery query) {
        try {
            List<FoundIsbnCandidate> candidates = source.candidatesFor(query);
            LookupStatus status = candidates.isEmpty() ? LookupStatus.NOT_FOUND : LookupStatus.FOUND;
            return new SourceCandidates(new SourceResult(source.source(), status), candidates);
        } catch (RuntimeException exception) {
            LOG.warn(
                    "Searching ISBN of \"{}\" in {} failed: {}",
                    query.title().value(),
                    source.source(),
                    exception.toString());
            return failed(source);
        }
    }

    private SourceCandidates failed(IsbnCandidateSource source) {
        return new SourceCandidates(new SourceResult(source.source(), LookupStatus.FAILED), List.of());
    }
}
