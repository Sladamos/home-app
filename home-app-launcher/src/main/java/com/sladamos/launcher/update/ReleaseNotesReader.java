package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public class ReleaseNotesReader {

    private static final Logger log = LoggerFactory.getLogger(ReleaseNotesReader.class);
    private static final ReleaseNotes NO_NOTES = new ReleaseNotes(List.of());

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public ReleaseNotes read(byte[] content) {
        try {
            JsonNode changes = objectMapper.readTree(content).path("changes");
            List<ReleaseNote> notes = StreamSupport.stream(changes.spliterator(), false)
                    .map(change -> new ReleaseNote(
                            change.path("pl").asString(""), change.path("en").asString("")))
                    .filter(note -> !note.pl().isBlank() && !note.en().isBlank())
                    .toList();
            return new ReleaseNotes(notes);
        } catch (JacksonException exception) {
            log.info("Could not read the release notes: {}", exception.getMessage());
            return NO_NOTES;
        }
    }

    public ReleaseNotes readFile(Path file) {
        if (!Files.isRegularFile(file)) {
            return NO_NOTES;
        }
        try {
            byte[] content = Files.readAllBytes(file);
            return read(content);
        } catch (IOException exception) {
            log.info("Could not read the release notes in {}: {}", file, exception.getMessage());
            return NO_NOTES;
        }
    }
}
