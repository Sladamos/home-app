package com.sladamos.book.domain.statistics;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class InMemoryBookAwardRepository implements BookAwardRepository {

    private final Map<String, BookAward> awards = new TreeMap<>();

    @Override
    public Optional<BookAward> find(AwardPeriod period) {
        return Optional.ofNullable(awards.get(period.key()));
    }

    @Override
    public List<BookAward> all() {
        return List.copyOf(awards.values());
    }

    @Override
    public void save(BookAward award) {
        awards.put(award.period().key(), award);
    }

    @Override
    public void remove(AwardPeriod period) {
        awards.remove(period.key());
    }
}
