package com.sladamos.book.infrastructure.lookup;

import com.sladamos.book.application.lookup.FoundSeries;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class SeriesNumbering {

    private static final Pattern PART_AT_END = Pattern.compile(
            "^(.+?)[\\s,.;:-]+(?:księga|ks|tom|t|część|cz)\\.?\\s+([\\p{L}\\d]+)\\.?\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Map<String, Integer> ORDINAL_STEMS = Map.of(
            "pierwsz", 1,
            "drug", 2,
            "trzeci", 3,
            "czwart", 4,
            "piąt", 5,
            "szóst", 6,
            "siódm", 7,
            "ósm", 8,
            "dziewiąt", 9,
            "dziesiąt", 10);

    private final VolumeNumbers volumeNumbers;

    public SeriesNumbering(VolumeNumbers volumeNumbers) {
        this.volumeNumbers = volumeNumbers;
    }

    public FoundSeries seriesOf(String name, Integer part) {
        Matcher partAtEnd = PART_AT_END.matcher(name);
        if (!partAtEnd.matches()) {
            return new FoundSeries(name, part);
        }
        Optional<Integer> number = numberOf(partAtEnd.group(2));
        if (number.isEmpty()) {
            return new FoundSeries(name, part);
        }
        Integer chosenPart = part == null ? number.get() : part;
        return new FoundSeries(partAtEnd.group(1).strip(), chosenPart);
    }

    private Optional<Integer> numberOf(String word) {
        String lowered = word.toLowerCase(Locale.ROOT);
        Optional<Integer> ordinal = ORDINAL_STEMS.entrySet().stream()
                .filter(stem -> lowered.startsWith(stem.getKey()))
                .map(Map.Entry::getValue)
                .findFirst();
        return ordinal.isPresent() ? ordinal : volumeNumbers.volumeOf("tom " + lowered);
    }
}
