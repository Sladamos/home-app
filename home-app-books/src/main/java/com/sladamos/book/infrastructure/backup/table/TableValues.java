package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class TableValues {

    private static final Pattern WHOLE_NUMBER = Pattern.compile("(\\d{1,9})(?:[.,]0+)?");

    private static final Pattern YEAR = Pattern.compile("\\d{4}");

    private static final Pattern ISO_DATE = Pattern.compile("(\\d{4}-\\d{2}-\\d{2}).*");

    private static final LocalDate EXCEL_DAY_ZERO = LocalDate.of(1899, 12, 30);

    private static final int FIRST_EXCEL_DAY = 10_000;

    private static final int LAST_EXCEL_DAY = 2_958_465;

    private static final List<DateTimeFormatter> WRITTEN_DATES =
            List.of(DateTimeFormatter.ofPattern("d.M.yyyy"), DateTimeFormatter.ofPattern("d/M/yyyy"));

    public Optional<Integer> wholeNumberOf(String text) {
        Matcher matcher = WHOLE_NUMBER.matcher(text.replace(" ", ""));
        return matcher.matches() ? Optional.of(Integer.valueOf(matcher.group(1))) : Optional.empty();
    }

    public Optional<LocalDate> dayOf(String text) {
        String value = text.strip();
        Matcher iso = ISO_DATE.matcher(value);
        if (iso.matches()) {
            return parsed(iso.group(1), DateTimeFormatter.ISO_LOCAL_DATE);
        }
        Optional<Integer> number = wholeNumberOf(value);
        if (number.isPresent()) {
            int day = number.get();
            boolean excelDay = day >= FIRST_EXCEL_DAY && day <= LAST_EXCEL_DAY;
            return excelDay ? Optional.of(EXCEL_DAY_ZERO.plusDays(day)) : Optional.empty();
        }
        return WRITTEN_DATES.stream()
                .flatMap(format -> parsed(value, format).stream())
                .findFirst();
    }

    public Optional<PublicationDate> publicationOf(String text) {
        String value = text.strip();
        if (YEAR.matcher(value).matches()) {
            return valid(() -> new PublicationDate(Integer.parseInt(value)));
        }
        return dayOf(value).flatMap(day -> valid(() -> publicationOn(day)));
    }

    public <T> Optional<T> valid(Supplier<T> value) {
        try {
            return Optional.ofNullable(value.get());
        } catch (InvalidValueException exception) {
            return Optional.empty();
        }
    }

    private PublicationDate publicationOn(LocalDate day) {
        boolean onlyYearKnown = day.getDayOfYear() == 1;
        return onlyYearKnown ? new PublicationDate(day.getYear()) : new PublicationDate(day);
    }

    private Optional<LocalDate> parsed(String text, DateTimeFormatter format) {
        try {
            return Optional.of(LocalDate.parse(text, format));
        } catch (DateTimeParseException exception) {
            return Optional.empty();
        }
    }
}
