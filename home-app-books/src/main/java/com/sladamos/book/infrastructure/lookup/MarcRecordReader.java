package com.sladamos.book.infrastructure.lookup;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class MarcRecordReader {

    public MarcRecord read(JsonNode marc) {
        Map<String, String> controlFields = new HashMap<>();
        Map<String, List<MarcField>> dataFields = new HashMap<>();
        for (JsonNode field : marc.path("fields")) {
            for (Map.Entry<String, JsonNode> tagged : field.properties()) {
                JsonNode value = tagged.getValue();
                if (value.isString()) {
                    controlFields.put(tagged.getKey(), value.asString());
                } else {
                    dataFields
                            .computeIfAbsent(tagged.getKey(), tag -> new ArrayList<>())
                            .add(fieldOf(value));
                }
            }
        }
        return new MarcRecord(controlFields, dataFields);
    }

    private MarcField fieldOf(JsonNode value) {
        List<Map.Entry<String, String>> subfields = new ArrayList<>();
        for (JsonNode subfield : value.path("subfields")) {
            for (Map.Entry<String, JsonNode> coded : subfield.properties()) {
                subfields.add(new AbstractMap.SimpleEntry<>(
                        coded.getKey(), coded.getValue().asString()));
            }
        }
        return new MarcField(subfields);
    }
}
