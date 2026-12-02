package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.regex.Pattern;

public record CoverColor(String value) {

    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9a-f]{6}");
    private static final int HEX_RADIX = 16;

    public static final CoverColor DEFAULT = new CoverColor("#6d28d9");

    public CoverColor {
        if (value == null) {
            throw new InvalidValueException("book.validation.coverColor");
        }
        value = value.strip().toLowerCase(Locale.ROOT);
        if (!HEX_COLOR.matcher(value).matches()) {
            throw new InvalidValueException("book.validation.coverColor");
        }
    }

    public PaletteColor shade() {
        return Arrays.stream(PaletteColor.values())
                .min(Comparator.comparingDouble(candidate -> distanceTo(candidate.color())))
                .orElseThrow();
    }

    private double distanceTo(CoverColor other) {
        int red = channel(1);
        int otherRed = other.channel(1);
        double redMean = (red + otherRed) / 2.0;
        int redDifference = red - otherRed;
        int greenDifference = channel(3) - other.channel(3);
        int blueDifference = channel(5) - other.channel(5);
        return (2 + redMean / 256) * redDifference * redDifference
                + 4.0 * greenDifference * greenDifference
                + (2 + (255 - redMean) / 256) * blueDifference * blueDifference;
    }

    private int channel(int start) {
        return Integer.parseInt(value.substring(start, start + 2), HEX_RADIX);
    }
}
