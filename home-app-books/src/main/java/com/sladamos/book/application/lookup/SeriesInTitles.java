package com.sladamos.book.application.lookup;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SeriesInTitles {

    private static final Pattern SERIES_BEFORE_TITLE = Pattern.compile("^(.+?)\\.\\s+(.+)$");

    public List<FoundEdition> separated(List<FoundEdition> editions) {
        Map<String, String> titlesByKey = new LinkedHashMap<>();
        editions.stream()
                .map(FoundEdition::title)
                .filter(Objects::nonNull)
                .forEach(title -> titlesByKey.putIfAbsent(keyOf(title), title));
        List<String> seriesKeys = editions.stream()
                .map(FoundEdition::series)
                .filter(Objects::nonNull)
                .map(series -> keyOf(series.name()))
                .toList();
        FoundTitles foundTitles = new FoundTitles(titlesByKey, seriesKeys);
        return editions.stream().map(edition -> separated(edition, foundTitles)).toList();
    }

    private FoundEdition separated(FoundEdition edition, FoundTitles foundTitles) {
        if (edition.title() == null) {
            return edition;
        }
        Optional<String> withoutSeries = titleWithoutSeries(edition.title(), foundTitles);
        if (withoutSeries.isPresent()) {
            return edition.retitled(withoutSeries.get());
        }
        Matcher seriesFirst = SERIES_BEFORE_TITLE.matcher(edition.title());
        boolean seriesBeforeKnownTitle = seriesFirst.matches()
                && edition.series() == null
                && foundTitles.titlesByKey().containsKey(keyOf(seriesFirst.group(2)));
        if (seriesBeforeKnownTitle) {
            FoundSeries series = new FoundSeries(seriesFirst.group(1).strip(), edition.volume());
            return edition.partOf(series, seriesFirst.group(2).strip());
        }
        return edition;
    }

    private Optional<String> titleWithoutSeries(String title, FoundTitles foundTitles) {
        String key = keyOf(title);
        return foundTitles.titlesByKey().entrySet().stream()
                .filter(shorter -> key.startsWith(shorter.getKey() + " "))
                .filter(shorter -> foundTitles.seriesKeys().stream()
                        .anyMatch(series ->
                                key.substring(shorter.getKey().length()).contains(series)))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    private String keyOf(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private record FoundTitles(Map<String, String> titlesByKey, List<String> seriesKeys) {}
}
