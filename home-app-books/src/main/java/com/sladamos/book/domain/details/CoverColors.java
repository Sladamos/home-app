package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record CoverColors(List<CoverColor> colors) {

    public static final int MAX_COLORS = 5;

    public static final CoverColors DEFAULT = new CoverColors(List.of(CoverColor.PURPLE));

    public CoverColors {
        if (colors == null
                || colors.isEmpty()
                || colors.size() > MAX_COLORS
                || colors.stream().anyMatch(Objects::isNull)) {
            throw new InvalidValueException("book.validation.coverColors");
        }
        if (new HashSet<>(colors).size() != colors.size()) {
            throw new InvalidValueException("book.validation.coverColors");
        }
        colors = List.copyOf(colors);
    }

    public CoverColor main() {
        return colors.getFirst();
    }

    public boolean include(CoverColor wanted) {
        return colors.stream().anyMatch(color -> color.belongsTo(wanted));
    }
}
