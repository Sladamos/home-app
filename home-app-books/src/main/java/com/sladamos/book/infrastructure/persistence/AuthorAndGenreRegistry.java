package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Genre;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class AuthorAndGenreRegistry {

    private final AuthorJpaEntityRepository authorJpaEntityRepository;
    private final GenreJpaEntityRepository genreJpaEntityRepository;

    public AuthorAndGenreRegistry(
            AuthorJpaEntityRepository authorJpaEntityRepository, GenreJpaEntityRepository genreJpaEntityRepository) {
        this.authorJpaEntityRepository = authorJpaEntityRepository;
        this.genreJpaEntityRepository = genreJpaEntityRepository;
    }

    public Set<AuthorJpaEntity> authorsNamed(Set<AuthorName> names) {
        List<String> keys = names.stream().map(AuthorName::key).toList();
        List<AuthorJpaEntity> stored = authorJpaEntityRepository.findAllByNameKeyIn(keys);
        Map<String, AuthorJpaEntity> authorsByKey =
                stored.stream().collect(Collectors.toMap(AuthorJpaEntity::getNameKey, Function.identity()));
        return names.stream()
                .map(name -> authorsByKey.computeIfAbsent(name.key(), key -> registerAuthor(name)))
                .collect(Collectors.toCollection(HashSet::new));
    }

    public Set<GenreJpaEntity> genresNamed(Set<Genre> names) {
        List<String> keys = names.stream().map(Genre::key).toList();
        List<GenreJpaEntity> stored = genreJpaEntityRepository.findAllByNameKeyIn(keys);
        Map<String, GenreJpaEntity> genresByKey =
                stored.stream().collect(Collectors.toMap(GenreJpaEntity::getNameKey, Function.identity()));
        return names.stream()
                .map(name -> genresByKey.computeIfAbsent(name.key(), key -> registerGenre(name)))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private AuthorJpaEntity registerAuthor(AuthorName name) {
        AuthorJpaEntity author = new AuthorJpaEntity(name);
        return authorJpaEntityRepository.save(author);
    }

    private GenreJpaEntity registerGenre(Genre name) {
        GenreJpaEntity genre = new GenreJpaEntity(name);
        return genreJpaEntityRepository.save(genre);
    }
}
