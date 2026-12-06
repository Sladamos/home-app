package com.sladamos.book.api;

import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Component
public class JsonMergePatch {

    private final ObjectMapper objectMapper;

    public JsonMergePatch(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode applied(JsonNode target, JsonNode patch) {
        if (!patch.isObject()) {
            return patch.deepCopy();
        }
        ObjectNode result = objectMapper.createObjectNode();
        if (target != null && target.isObject()) {
            target.properties().forEach(field -> result.set(field.getKey(), field.getValue()));
        }
        patch.properties().forEach(field -> mergeField(result, field));
        return result;
    }

    private void mergeField(ObjectNode result, Map.Entry<String, JsonNode> field) {
        String name = field.getKey();
        JsonNode value = field.getValue();
        if (value.isNull()) {
            result.remove(name);
            return;
        }
        JsonNode merged = applied(result.get(name), value);
        result.set(name, merged);
    }
}
