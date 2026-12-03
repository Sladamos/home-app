package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class SeriesCells {

    private static final Pattern NAME_WITH_PART = Pattern.compile(
            "^(.*?)[\\s,.-]*(?:(?:cz\\.?|część|tom|t\\.|vol\\.?|part|#)\\s*)?(\\d{1,3})$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private final TableWords tableWords;

    private final TableValues tableValues;

    public SeriesCells(TableWords tableWords, TableValues tableValues) {
        this.tableWords = tableWords;
        this.tableValues = tableValues;
    }

    public Optional<SeriesCell> seriesOf(TableRow row) {
        Optional<String> written = row.text(LibraryColumn.SERIES);
        if (written.isEmpty()) {
            return Optional.empty();
        }
        String name = written.get();
        Optional<Integer> part = row.text(LibraryColumn.SERIES_PART).flatMap(tableValues::wholeNumberOf);
        Optional<SeriesSlot> place = row.text(LibraryColumn.SERIES_PLACE)
                .flatMap(text -> tableWords.seriesSlots().valueOf(text));
        Matcher withPart = NAME_WITH_PART.matcher(name);
        boolean partInName = part.isEmpty() && place.isEmpty() && withPart.matches();
        if (partInName && !withPart.group(1).isBlank()) {
            name = withPart.group(1).strip();
            part = Optional.of(Integer.valueOf(withPart.group(2)));
        }
        SeriesSlot slot = place.orElse(part.isPresent() ? SeriesSlot.PART : SeriesSlot.UNNUMBERED);
        Integer partOfSlot = slot.numbered() ? part.orElse(null) : null;
        boolean valid =
                tableValues.valid(() -> new SeriesPosition(slot, partOfSlot)).isPresent();
        return Optional.of(
                valid ? new SeriesCell(name, slot, partOfSlot) : new SeriesCell(name, SeriesSlot.UNNUMBERED, null));
    }
}
