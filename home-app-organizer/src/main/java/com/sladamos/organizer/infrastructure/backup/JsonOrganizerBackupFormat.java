package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.OrganizerBackup;
import com.sladamos.organizer.application.backup.OrganizerBackupFormat;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class JsonOrganizerBackupFormat implements OrganizerBackupFormat {

    private static final int FORMAT_VERSION = 1;

    private static final String UNREADABLE = "organizer.backup.format";

    private final ObjectMapper objectMapper;
    private final OrganizerBackupDocumentMapper organizerBackupDocumentMapper;

    public JsonOrganizerBackupFormat(
            ObjectMapper objectMapper, OrganizerBackupDocumentMapper organizerBackupDocumentMapper) {
        this.objectMapper = objectMapper;
        this.organizerBackupDocumentMapper = organizerBackupDocumentMapper;
    }

    @Override
    public byte[] write(OrganizerBackup backup) {
        OrganizerContents contents = backup.contents();
        OrganizerBackupDocument document = new OrganizerBackupDocument(
                FORMAT_VERSION,
                backup.createdAt(),
                organizerBackupDocumentMapper.taskDocuments(contents),
                organizerBackupDocumentMapper.completionDocuments(contents),
                organizerBackupDocumentMapper.settingsDocument(contents),
                organizerBackupDocumentMapper.warrantyDocuments(contents),
                organizerBackupDocumentMapper.stickyNoteDocuments(contents),
                organizerBackupDocumentMapper.checklistDocuments(contents),
                organizerBackupDocumentMapper.equipmentDocuments(contents),
                organizerBackupDocumentMapper.notePageDocuments(contents),
                organizerBackupDocumentMapper.notePictureDocuments(contents),
                organizerBackupDocumentMapper.noteDrawingDocuments(contents));
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(document);
    }

    @Override
    public OrganizerBackup read(byte[] file) {
        try {
            OrganizerBackupDocument document = objectMapper.readValue(file, OrganizerBackupDocument.class);
            return Optional.ofNullable(document)
                    .filter(this::isComplete)
                    .map(this::backupOf)
                    .orElseThrow(() -> new OrganizerRuleViolationException(UNREADABLE));
        } catch (JacksonException | InvalidOrganizerValueException | OrganizerRuleViolationException exception) {
            throw new OrganizerRuleViolationException(UNREADABLE);
        }
    }

    private boolean isComplete(OrganizerBackupDocument document) {
        return document.formatVersion() == FORMAT_VERSION
                && document.createdAt() != null
                && document.tasks() != null
                && document.completions() != null
                && document.settings() != null;
    }

    private OrganizerBackup backupOf(OrganizerBackupDocument document) {
        OrganizerContents contents = organizerBackupDocumentMapper.toContents(document);
        return new OrganizerBackup(document.createdAt(), contents);
    }
}
