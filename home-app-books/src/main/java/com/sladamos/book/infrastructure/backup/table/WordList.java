package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.book.application.text.WordKeys;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class WordList<E extends Enum<E>> {

    private final Map<E, List<String>> words;

    private final Map<String, E> valuesByKey = new HashMap<>();

    private final WordKeys wordKeys;

    public WordList(Map<E, List<String>> words, WordKeys wordKeys) {
        this.words = Map.copyOf(words);
        this.wordKeys = wordKeys;
        words.forEach((value, names) -> {
            valuesByKey.put(wordKeys.keyOf(value.name()), value);
            names.forEach(name -> valuesByKey.put(wordKeys.keyOf(name), value));
        });
    }

    public String wordOf(E value, TableLanguage language) {
        List<String> names = words.get(value);
        return language == TableLanguage.PL ? names.get(0) : names.get(1);
    }

    public Optional<E> valueOf(String word) {
        return Optional.ofNullable(valuesByKey.get(wordKeys.keyOf(word)));
    }
}
