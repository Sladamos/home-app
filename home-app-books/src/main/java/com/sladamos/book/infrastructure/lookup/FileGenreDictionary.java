package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.GenreDictionary;
import com.sladamos.book.domain.details.GenreKey;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class FileGenreDictionary implements GenreDictionary {

    private static final String DICTIONARY = "books/lookup/genre-dictionary.txt";

    private static final String COMMENT = "#";

    private static final String SEPARATOR = "|";

    private final Map<GenreKey, String> entries = new HashMap<>();

    public FileGenreDictionary() {
        try (InputStream input = new ClassPathResource(DICTIONARY).getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            reader.lines().map(String::strip).filter(this::isEntry).forEach(this::add);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public Optional<String> entryFor(GenreKey key) {
        return Optional.ofNullable(entries.get(key));
    }

    private boolean isEntry(String line) {
        return !line.isEmpty() && !line.startsWith(COMMENT) && line.contains(SEPARATOR);
    }

    private void add(String line) {
        int separator = line.indexOf(SEPARATOR);
        GenreKey key = new GenreKey(line.substring(0, separator).strip());
        entries.putIfAbsent(key, line.substring(separator + 1).strip());
    }
}
