package com.sladamos.book.infrastructure.lookup;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class VolumeNumbers {

    private static final Pattern VOLUME = Pattern.compile(
            "^\\s*(?:t|tom|cz|część|vol|volume|book|ks|księga|pt|part)\\.?\\s*([0-9]{1,3}|[ivxl]{1,6})\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Pattern BARE_NUMBER = Pattern.compile("^\\s*([0-9]{1,3})\\s*[.,;:/]*\\s*$");

    private static final List<String> ROMAN_DIGITS = List.of("i", "v", "x", "l");

    private static final List<Integer> ROMAN_VALUES = List.of(1, 5, 10, 50);

    public Optional<Integer> volumeOf(String text) {
        Matcher named = VOLUME.matcher(text);
        if (named.find()) {
            return numberOf(named.group(1).toLowerCase(Locale.ROOT));
        }
        Matcher bare = BARE_NUMBER.matcher(text);
        return bare.find() ? Optional.of(Integer.valueOf(bare.group(1))) : Optional.empty();
    }

    private Optional<Integer> numberOf(String number) {
        if (number.chars().allMatch(Character::isDigit)) {
            return Optional.of(Integer.valueOf(number));
        }
        int total = 0;
        for (int index = 0; index < number.length(); index++) {
            int value = romanValueOf(number.charAt(index));
            boolean smallerBeforeBigger = index + 1 < number.length() && value < romanValueOf(number.charAt(index + 1));
            total += smallerBeforeBigger ? -value : value;
        }
        return total > 0 ? Optional.of(total) : Optional.empty();
    }

    private int romanValueOf(char digit) {
        int index = ROMAN_DIGITS.indexOf(String.valueOf(digit));
        return ROMAN_VALUES.get(index);
    }
}
