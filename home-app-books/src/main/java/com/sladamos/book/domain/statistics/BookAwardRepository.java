package com.sladamos.book.domain.statistics;

import java.util.List;
import java.util.Optional;

public interface BookAwardRepository {

    Optional<BookAward> find(AwardPeriod period);

    List<BookAward> all();

    void save(BookAward award);

    void remove(AwardPeriod period);
}
