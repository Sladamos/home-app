package com.sladamos.book.domain.statistics;

import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class InMemoryReadingChallengeRepository implements ReadingChallengeRepository {

    private final Map<Year, ReadingChallenge> challenges = new TreeMap<>();

    @Override
    public Optional<ReadingChallenge> find(Year year) {
        return Optional.ofNullable(challenges.get(year));
    }

    @Override
    public List<ReadingChallenge> all() {
        return List.copyOf(challenges.values());
    }

    @Override
    public void save(ReadingChallenge challenge) {
        challenges.put(challenge.year(), challenge);
    }
}
