package com.sladamos.book.application.lookup;

import com.sladamos.book.application.text.WordKeys;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class IsbnCandidateRanking {

    private static final int MAX_CANDIDATES = 8;

    private static final int MIN_PUBLISHER_KEY = 3;

    private static final int SAME_TITLE_SCORE = 6;

    private static final int LONGER_TITLE_SCORE = 3;

    private static final int PUBLISHER_SCORE = 3;

    private static final int YEAR_SCORE = 2;

    private static final List<String> PUBLISHER_WORDS =
            List.of("wydawnictwo", "wydawnictwa", "publishing", "publishers");

    private final WordKeys wordKeys;

    public IsbnCandidateRanking(WordKeys wordKeys) {
        this.wordKeys = wordKeys;
    }

    public List<IsbnCandidate> ranked(IsbnCandidatesQuery query, List<FoundIsbnCandidate> found) {
        return found.stream()
                .map(candidate -> candidateFor(query, candidate))
                .sorted(Comparator.comparingInt((IsbnCandidate candidate) -> scoreOf(query, candidate))
                        .reversed()
                        .thenComparing(IsbnCandidate::year, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(MAX_CANDIDATES)
                .toList();
    }

    private IsbnCandidate candidateFor(IsbnCandidatesQuery query, FoundIsbnCandidate found) {
        boolean samePublisher = samePublisher(query.publisher(), found.publisher());
        boolean sameYear = query.year() != null && query.year().equals(found.year());
        return new IsbnCandidate(
                found.isbn().value(),
                found.title(),
                found.authors(),
                found.publisher(),
                found.year(),
                samePublisher,
                sameYear);
    }

    private int scoreOf(IsbnCandidatesQuery query, IsbnCandidate candidate) {
        int publisherScore = candidate.samePublisher() ? PUBLISHER_SCORE : 0;
        int yearScore = candidate.sameYear() ? YEAR_SCORE : nearYearScore(query.year(), candidate.year());
        return publisherScore + yearScore + titleScore(query.title().value(), candidate.title());
    }

    private int nearYearScore(Integer wanted, Integer found) {
        return wanted != null && found != null && Math.abs(wanted - found) == 1 ? 1 : 0;
    }

    private int titleScore(String wanted, String found) {
        String wantedKey = wordKeys.keyOf(wanted);
        String foundKey = wordKeys.keyOf(Objects.requireNonNullElse(found, ""));
        if (foundKey.equals(wantedKey)) {
            return SAME_TITLE_SCORE;
        }
        return foundKey.startsWith(wantedKey) ? LONGER_TITLE_SCORE : 0;
    }

    private boolean samePublisher(String wanted, String found) {
        Optional<String> wantedKey = publisherKeyOf(wanted);
        Optional<String> foundKey = publisherKeyOf(found);
        if (wantedKey.isEmpty() || foundKey.isEmpty()) {
            return false;
        }
        return wantedKey.get().contains(foundKey.get()) || foundKey.get().contains(wantedKey.get());
    }

    private Optional<String> publisherKeyOf(String publisher) {
        if (publisher == null) {
            return Optional.empty();
        }
        String key = wordKeys.keyOf(publisher);
        for (String word : PUBLISHER_WORDS) {
            key = key.replace(word, "");
        }
        return key.length() >= MIN_PUBLISHER_KEY ? Optional.of(key) : Optional.empty();
    }
}
