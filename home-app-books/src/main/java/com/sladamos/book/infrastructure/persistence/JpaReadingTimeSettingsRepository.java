package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import com.sladamos.book.domain.statistics.ReadingTimeSettingsRepository;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaReadingTimeSettingsRepository implements ReadingTimeSettingsRepository {

    private static final Integer SETTINGS_ID = 1;

    private final ReadingTimeSettingJpaEntityRepository readingTimeSettingJpaEntityRepository;

    private final GenreJpaEntityRepository genreJpaEntityRepository;

    public JpaReadingTimeSettingsRepository(
            ReadingTimeSettingJpaEntityRepository readingTimeSettingJpaEntityRepository,
            GenreJpaEntityRepository genreJpaEntityRepository) {
        this.readingTimeSettingJpaEntityRepository = readingTimeSettingJpaEntityRepository;
        this.genreJpaEntityRepository = genreJpaEntityRepository;
    }

    @Override
    public ReadingPace pace() {
        return readingTimeSettingJpaEntityRepository
                .findById(SETTINGS_ID)
                .map(ReadingTimeSettingJpaEntity::getPace)
                .map(ReadingPace::valueOf)
                .orElse(ReadingPace.AVERAGE);
    }

    @Override
    public void changePace(ReadingPace pace) {
        ReadingTimeSettingJpaEntity entity = readingTimeSettingJpaEntityRepository
                .findById(SETTINGS_ID)
                .orElseGet(() -> new ReadingTimeSettingJpaEntity(SETTINGS_ID));
        entity.setPace(pace.name());
        readingTimeSettingJpaEntityRepository.save(entity);
    }

    @Override
    public Map<Genre, ReadingFactor> chosenFactors() {
        return genreJpaEntityRepository.findAllByReadingFactorIsNotNull().stream()
                .collect(Collectors.toMap(
                        genre -> new Genre(genre.getName()), genre -> new ReadingFactor(genre.getReadingFactor())));
    }

    @Override
    public void changeFactor(GenreId genre, ReadingFactor factor) {
        genreJpaEntityRepository.findById(genre.value()).ifPresent(entity -> entity.setReadingFactor(factor.value()));
    }

    @Override
    public void resetFactor(GenreId genre) {
        genreJpaEntityRepository.findById(genre.value()).ifPresent(entity -> entity.setReadingFactor(null));
    }
}
