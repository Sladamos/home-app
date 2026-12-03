package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.GenreKey;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class GenreTranslationService {

    private static final int MAX_GENRES = 4;

    private static final Locale POLISH = Locale.forLanguageTag("pl");

    private static final String TRAILING_PUNCTUATION = "[\\s.,;:/]+$";

    private final GenreDictionary genreDictionary;

    public GenreTranslationService(GenreDictionary genreDictionary) {
        this.genreDictionary = genreDictionary;
    }

    public List<String> translate(List<FoundGenre> foundGenres) {
        List<String> genres = new ArrayList<>();
        Set<GenreKey> taken = new HashSet<>();
        for (FoundGenre foundGenre : foundGenres) {
            Optional<String> genre = translationOf(foundGenre);
            genre.filter(name -> taken.add(new GenreKey(name))).ifPresent(genres::add);
        }
        return genres.stream().limit(MAX_GENRES).toList();
    }

    private Optional<String> translationOf(FoundGenre foundGenre) {
        String name = foundGenre.name().replaceAll(TRAILING_PUNCTUATION, "").strip();
        GenreKey key = new GenreKey(name);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> entry = genreDictionary.entryFor(key);
        if (entry.isPresent()) {
            return entry.filter(genre -> !genre.isBlank());
        }
        return foundGenre.polish() ? Optional.of(capitalized(name)) : Optional.empty();
    }

    private String capitalized(String name) {
        return name.substring(0, 1).toUpperCase(POLISH) + name.substring(1);
    }
}
