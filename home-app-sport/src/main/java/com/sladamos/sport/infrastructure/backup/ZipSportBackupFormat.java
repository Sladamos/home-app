package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.application.backup.SportBackup;
import com.sladamos.sport.application.backup.SportBackupFormat;
import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class ZipSportBackupFormat implements SportBackupFormat {

    private static final String CONTENTS = "contents.json";

    private static final String UNREADABLE = "sport.backup.format";

    private final ObjectMapper objectMapper;
    private final SportBackupDocumentMapper sportBackupDocumentMapper;

    public ZipSportBackupFormat(ObjectMapper objectMapper, SportBackupDocumentMapper sportBackupDocumentMapper) {
        this.objectMapper = objectMapper;
        this.sportBackupDocumentMapper = sportBackupDocumentMapper;
    }

    @Override
    public byte[] write(SportBackup backup) {
        SportBackupDocument document = sportBackupDocumentMapper.documentOf(backup);
        byte[] contents = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(document);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry(CONTENTS));
            zip.write(contents);
            zip.closeEntry();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return bytes.toByteArray();
    }

    @Override
    public SportBackup read(byte[] file) {
        try {
            byte[] contents = contentsOf(file).orElseThrow(() -> new SportRuleViolationException(UNREADABLE));
            SportBackupDocument document = objectMapper.readValue(contents, SportBackupDocument.class);
            return Optional.ofNullable(document)
                    .filter(this::isComplete)
                    .map(sportBackupDocumentMapper::backupOf)
                    .orElseThrow(() -> new SportRuleViolationException(UNREADABLE));
        } catch (IOException | JacksonException | InvalidSportValueException | SportRuleViolationException exception) {
            throw new SportRuleViolationException(UNREADABLE);
        }
    }

    private Optional<byte[]> contentsOf(byte[] file) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (CONTENTS.equals(entry.getName())) {
                    return Optional.of(zip.readAllBytes());
                }
            }
        }
        return Optional.empty();
    }

    private boolean isComplete(SportBackupDocument document) {
        return document.formatVersion() == SportBackupDocumentMapper.FORMAT_VERSION
                && document.createdAt() != null
                && document.swims() != null
                && document.weights() != null
                && document.bloodPressures() != null;
    }
}
