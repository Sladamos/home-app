package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.details.GenreRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
public class JpaGenreRepository implements GenreRepository {

    private final GenreJpaEntityRepository genreJpaEntityRepository;
    private final BookJpaEntityRepository bookJpaEntityRepository;
    private final SeriesJpaEntityRepository seriesJpaEntityRepository;

    public JpaGenreRepository(
            GenreJpaEntityRepository genreJpaEntityRepository,
            BookJpaEntityRepository bookJpaEntityRepository,
            SeriesJpaEntityRepository seriesJpaEntityRepository) {
        this.genreJpaEntityRepository = genreJpaEntityRepository;
        this.bookJpaEntityRepository = bookJpaEntityRepository;
        this.seriesJpaEntityRepository = seriesJpaEntityRepository;
    }

    @Override
    public boolean exists(GenreId id) {
        return genreJpaEntityRepository.existsById(id.value());
    }

    @Override
    public Optional<GenreId> findIdOf(Genre genre) {
        return genreJpaEntityRepository.findByNameKey(genre.key()).map(entity -> new GenreId(entity.getId()));
    }

    @Override
    public void rename(GenreId id, Genre name) {
        GenreJpaEntity genre = genreJpaEntityRepository.getReferenceById(id.value());
        genre.rename(name);
    }

    @Override
    public void moveBooksAndSeries(GenreId from, GenreId to) {
        GenreJpaEntity source = genreJpaEntityRepository.getReferenceById(from.value());
        GenreJpaEntity target = genreJpaEntityRepository.getReferenceById(to.value());
        List<BookJpaEntity> books = bookJpaEntityRepository.findAllByGenresId(from.value());
        GenreMove genreMove = new GenreMove(source, target);
        books.forEach(book -> swap(book.getGenres(), genreMove));
        List<SeriesJpaEntity> series = seriesJpaEntityRepository.findAllByGenresId(from.value());
        series.forEach(oneSeries -> swap(oneSeries.getGenres(), genreMove));
    }

    @Override
    public void remove(GenreId id) {
        genreJpaEntityRepository.deleteById(id.value());
    }

    private void swap(Set<GenreJpaEntity> genres, GenreMove genreMove) {
        genres.remove(genreMove.source());
        genres.add(genreMove.target());
    }

    private record GenreMove(GenreJpaEntity source, GenreJpaEntity target) {}
}
