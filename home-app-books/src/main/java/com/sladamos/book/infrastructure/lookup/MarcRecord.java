package com.sladamos.book.infrastructure.lookup;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record MarcRecord(Map<String, String> controlFields, Map<String, List<MarcField>> dataFields) {

    public MarcRecord {
        controlFields = Map.copyOf(controlFields);
        dataFields = Map.copyOf(dataFields);
    }

    public Optional<String> control(String tag) {
        return Optional.ofNullable(controlFields.get(tag));
    }

    public List<MarcField> fields(String tag) {
        return dataFields.getOrDefault(tag, List.of());
    }

    public Optional<MarcField> field(String tag) {
        return fields(tag).stream().findFirst();
    }
}
