package com.sladamos.flat.domain.plan;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.util.regex.Pattern;

public record PlanValues(String messageKey) {

    public static final int FARTHEST = 100_000;

    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    private static final Pattern LOOK = Pattern.compile("[a-z0-9]{1,20}");

    public void require(boolean possible) {
        if (!possible) {
            throw new InvalidFlatValueException(messageKey);
        }
    }

    public String name(String value) {
        String name = value == null ? "" : value.strip();
        require(!name.isEmpty() && name.length() <= 60);
        return name;
    }

    public String color(String value) {
        String color = value == null ? "" : value;
        require(color.isEmpty() || COLOR.matcher(color).matches());
        return color;
    }

    public String look(String value) {
        require(value != null && LOOK.matcher(value).matches());
        return value;
    }

    public void position(int value) {
        require(Math.abs(value) <= FARTHEST);
    }
}
