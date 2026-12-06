package com.sladamos.book.domain.statistics;

import java.time.Year;
import java.util.List;
import java.util.Optional;

public interface ReadingChallengeRepository {

    Optional<ReadingChallenge> find(Year year);

    List<ReadingChallenge> all();

    void save(ReadingChallenge challenge);
}
