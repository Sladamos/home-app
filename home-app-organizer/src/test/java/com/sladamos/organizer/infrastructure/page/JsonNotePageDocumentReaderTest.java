package com.sladamos.organizer.infrastructure.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.page.NotePageDocument;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class JsonNotePageDocumentReaderTest {

    private final JsonNotePageDocumentReader reader = new JsonNotePageDocumentReader(new ObjectMapper());

    @Test
    void readsTheTextOfEveryBlock() {
        String json =
                """
                {"type":"doc","content":[
                 {"type":"heading","attrs":{"level":2},"content":[{"type":"text","text":"Konsument"}]},
                 {"type":"paragraph","content":[{"type":"text","text":"Tylko w "},{"type":"text","text":"partycji","marks":[{"type":"bold"}]}]},
                 {"type":"taskList","content":[{"type":"taskItem","attrs":{"checked":true},"content":[
                   {"type":"paragraph","content":[{"type":"text","text":"mleko"}]}]}]},
                 {"type":"formulaBlock","attrs":{"latex":"E = mc^2"}},
                 {"type":"picture","attrs":{"id":"0b213d0b-801f-48d0-89ee-d52da70356fa","share":80}}]}""";

        NotePageDocument document = reader.read(json);

        assertThat(document.json()).isEqualTo(json);
        assertThat(document.text()).isEqualTo("Konsument Tylko w partycji mleko E = mc^2");
    }

    @Test
    void refusesWhatIsNotADocument() {
        for (String json : List.of("", "nie json", "[]", "{\"type\":\"paragraph\"}", "null", "[".repeat(5000))) {
            assertThatThrownBy(() -> reader.read(json))
                    .isInstanceOf(InvalidOrganizerValueException.class)
                    .hasMessageContaining("organizer.validation.pageDocument");
        }
        assertThatThrownBy(() -> reader.read(null)).isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void refusesATooLongDocument() {
        String json = "{\"type\":\"doc\",\"content\":[{\"type\":\"text\",\"text\":\""
                + "a".repeat(NotePageDocument.MAX_LENGTH) + "\"}]}";

        assertThatThrownBy(() -> reader.read(json)).hasMessageContaining("organizer.validation.pageSize");
    }
}
