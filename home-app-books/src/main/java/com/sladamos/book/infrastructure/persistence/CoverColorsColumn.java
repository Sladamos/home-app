package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.CoverColor;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CoverColorsColumn {

    private static final String SEPARATOR = ",";

    public String toColumn(List<CoverColor> colors) {
        return colors.stream().map(CoverColor::name).collect(Collectors.joining(SEPARATOR));
    }

    public List<CoverColor> fromColumn(String column) {
        return Arrays.stream(column.split(SEPARATOR))
                .map(String::strip)
                .map(CoverColor::valueOf)
                .toList();
    }
}
