package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.statistics.ReadingFactor;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class DefaultReadingFactors {

    private final List<GenreFactorRule> rules = List.of(
            new GenreFactorRule(List.of("komiks", "manga", "comic", "graphic novel"), new ReadingFactor("0.3")),
            new GenreFactorRule(List.of("poezj", "wiersz", "poetry"), new ReadingFactor("0.5")),
            new GenreFactorRule(List.of("dziec", "children"), new ReadingFactor("0.6")),
            new GenreFactorRule(
                    List.of("reportaż", "literatura faktu", "naukow", "biografi", "non-fiction", "popular science"),
                    new ReadingFactor("1.3")));

    private final ReadingFactor regular = new ReadingFactor("1.0");

    public ReadingFactor of(Genre genre) {
        String name = genre.value().toLowerCase(Locale.ROOT);
        return rules.stream()
                .filter(rule -> rule.matches(name))
                .map(GenreFactorRule::factor)
                .findFirst()
                .orElse(regular);
    }

    private record GenreFactorRule(List<String> fragments, ReadingFactor factor) {

        private boolean matches(String name) {
            return fragments.stream().anyMatch(name::contains);
        }
    }
}
