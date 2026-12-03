package com.sladamos.book.infrastructure.lookup;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record MarcField(List<Map.Entry<String, String>> subfields) {

    public MarcField {
        subfields = List.copyOf(subfields);
    }

    public List<String> all(String code) {
        return subfields.stream()
                .filter(subfield -> subfield.getKey().equals(code))
                .map(Map.Entry::getValue)
                .toList();
    }

    public Optional<String> first(String code) {
        return all(code).stream().findFirst();
    }
}
