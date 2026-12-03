package com.sladamos.book.infrastructure.lookup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class EnglishTitles {

    private static final Set<String> SMALL_WORDS = Set.of(
            "a", "an", "and", "as", "at", "but", "by", "for", "in", "nor", "of", "on", "or", "the", "to", "vs", "with");

    private static final String WORD_SEPARATOR = " ";

    public String titleCased(String title) {
        String[] words = title.split(WORD_SEPARATOR);
        List<String> cased = new ArrayList<>();
        for (int index = 0; index < words.length; index++) {
            boolean edge = index == 0 || index == words.length - 1;
            cased.add(casedWord(words[index], edge));
        }
        return String.join(WORD_SEPARATOR, cased);
    }

    private String casedWord(String word, boolean edge) {
        if (word.isEmpty() || hasCapitalInside(word)) {
            return word;
        }
        if (!edge && SMALL_WORDS.contains(word.toLowerCase(Locale.ROOT))) {
            return word.toLowerCase(Locale.ROOT);
        }
        return word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
    }

    private boolean hasCapitalInside(String word) {
        return word.length() > 1 && !word.substring(1).equals(word.substring(1).toLowerCase(Locale.ROOT));
    }
}
