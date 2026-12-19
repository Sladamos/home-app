package com.sladamos.organizer.infrastructure.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageDocumentReader;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class JsonNotePageDocumentReader implements NotePageDocumentReader {

    private static final String WRONG_DOCUMENT = "organizer.validation.pageDocument";

    private final ObjectMapper objectMapper;

    public JsonNotePageDocumentReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public NotePageDocument read(String json) {
        if (json == null) {
            throw new InvalidOrganizerValueException(WRONG_DOCUMENT);
        }
        if (json.length() > NotePageDocument.MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.pageSize");
        }
        JsonNode document = parsed(json);
        if (!document.isObject() || !"doc".equals(document.path("type").asString(""))) {
            throw new InvalidOrganizerValueException(WRONG_DOCUMENT);
        }
        return new NotePageDocument(json, textOf(document).strip().replaceAll("\\s+", " "));
    }

    private JsonNode parsed(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JacksonException exception) {
            throw new InvalidOrganizerValueException(WRONG_DOCUMENT);
        }
    }

    private String textOf(JsonNode node) {
        String type = node.path("type").asString("");
        if (type.equals("text")) {
            return node.path("text").asString("");
        }
        String own = node.path("attrs").path("latex").asString("");
        String inside =
                node.path("content").valueStream().map(this::textOf).collect(Collectors.joining());
        boolean inline = type.equals("formulaInline");
        return inline ? own : " " + own + inside + " ";
    }
}
