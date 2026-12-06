package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.statistics.ReadingChallenge;
import com.sladamos.book.domain.statistics.ReadingChallengeRepository;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaReadingChallengeRepository implements ReadingChallengeRepository {

    private final ReadingChallengeJpaEntityRepository readingChallengeJpaEntityRepository;

    public JpaReadingChallengeRepository(ReadingChallengeJpaEntityRepository readingChallengeJpaEntityRepository) {
        this.readingChallengeJpaEntityRepository = readingChallengeJpaEntityRepository;
    }

    @Override
    public Optional<ReadingChallenge> find(Year year) {
        return readingChallengeJpaEntityRepository.findById(year.getValue()).map(this::toChallenge);
    }

    @Override
    public List<ReadingChallenge> all() {
        return readingChallengeJpaEntityRepository.findAll().stream()
                .map(this::toChallenge)
                .toList();
    }

    @Override
    public void save(ReadingChallenge challenge) {
        Integer year = challenge.year().getValue();
        ReadingChallengeJpaEntity entity =
                readingChallengeJpaEntityRepository.findById(year).orElseGet(() -> new ReadingChallengeJpaEntity(year));
        entity.setBookGoal(challenge.books());
        entity.setPageGoal(challenge.pages());
        readingChallengeJpaEntityRepository.save(entity);
    }

    private ReadingChallenge toChallenge(ReadingChallengeJpaEntity entity) {
        return new ReadingChallenge(Year.of(entity.getYear()), entity.getBookGoal(), entity.getPageGoal());
    }
}
