package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesNotFoundException;
import com.sladamos.book.domain.series.SeriesRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSeriesRepository implements SeriesRepository {

    private final SeriesJpaEntityRepository seriesJpaEntityRepository;
    private final AuthorAndGenreRegistry authorAndGenreRegistry;

    public JpaSeriesRepository(
            SeriesJpaEntityRepository seriesJpaEntityRepository, AuthorAndGenreRegistry authorAndGenreRegistry) {
        this.seriesJpaEntityRepository = seriesJpaEntityRepository;
        this.authorAndGenreRegistry = authorAndGenreRegistry;
    }

    @Override
    public Optional<Series> findById(SeriesId id) {
        return seriesJpaEntityRepository.findWithGenresById(id.value()).map(this::toSeries);
    }

    @Override
    public Series get(SeriesId id) {
        return findById(id).orElseThrow(() -> new SeriesNotFoundException(id));
    }

    @Override
    public Optional<Series> findNamed(SeriesName name) {
        return seriesJpaEntityRepository.findByNameKey(name.key()).map(this::toSeries);
    }

    @Override
    public List<Series> all() {
        return seriesJpaEntityRepository.findAllBy().stream()
                .map(this::toSeries)
                .toList();
    }

    @Override
    public void save(Series series) {
        UUID id = series.id().value();
        SeriesJpaEntity entity = seriesJpaEntityRepository.findById(id).orElseGet(() -> new SeriesJpaEntity(id));
        entity.setName(series.name().value());
        entity.setNameKey(series.name().key());
        Set<GenreJpaEntity> genres = authorAndGenreRegistry.genresNamed(series.mainGenres());
        entity.setGenres(genres);
        seriesJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(SeriesId id) {
        seriesJpaEntityRepository.deleteById(id.value());
    }

    private Series toSeries(SeriesJpaEntity entity) {
        SeriesId id = new SeriesId(entity.getId());
        SeriesName name = new SeriesName(entity.getName());
        Set<Genre> genres = entity.getGenres().stream()
                .map(genre -> new Genre(genre.getName()))
                .collect(Collectors.toSet());
        return new Series(id, name, genres);
    }
}
