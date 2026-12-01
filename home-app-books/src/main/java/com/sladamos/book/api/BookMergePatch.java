package com.sladamos.book.api;

import com.sladamos.book.api.request.BookDetailsRequest;
import com.sladamos.book.api.request.PatchableBookFields;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Component
public class BookMergePatch {

    private static final String INVALID_PATCH = "book.validation.patch";

    private final ObjectMapper objectMapper;

    public BookMergePatch(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public PatchableBookFields apply(BookView current, JsonNode patch) {
        if (!patch.isObject()) {
            throw new InvalidValueException(INVALID_PATCH);
        }
        PatchableBookFields currentFields = editableFieldsOf(current);
        JsonNode currentNode = objectMapper.valueToTree(currentFields);
        JsonNode patchedNode = merged(currentNode, patch);
        try {
            return objectMapper.treeToValue(patchedNode, PatchableBookFields.class);
        } catch (JacksonException wrongType) {
            throw new InvalidValueException(INVALID_PATCH);
        }
    }

    private PatchableBookFields editableFieldsOf(BookView view) {
        DetailsView details = view.details();
        BookDetailsRequest editableDetails = new BookDetailsRequest(
                details.genres(),
                details.isbn(),
                details.description(),
                details.publisher(),
                details.pageCount(),
                details.rating(),
                details.favorite());
        return new PatchableBookFields(view.title(), view.authors(), editableDetails);
    }

    private JsonNode merged(JsonNode target, JsonNode patch) {
        if (!patch.isObject()) {
            return patch;
        }
        ObjectNode result = objectMapper.createObjectNode();
        for (Map.Entry<String, JsonNode> field : target.properties()) {
            JsonNode copy = field.getValue().deepCopy();
            result.set(field.getKey(), copy);
        }
        for (Map.Entry<String, JsonNode> field : patch.properties()) {
            String name = field.getKey();
            JsonNode value = field.getValue();
            if (value.isNull()) {
                result.remove(name);
            } else {
                JsonNode existing = result.path(name);
                JsonNode mergedValue = merged(existing, value);
                result.set(name, mergedValue);
            }
        }
        return result;
    }
}
