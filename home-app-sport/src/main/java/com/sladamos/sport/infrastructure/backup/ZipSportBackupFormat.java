package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.application.backup.SportBackup;
import com.sladamos.sport.application.backup.SportBackupFormat;
import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trail.TrackFile;
import com.sladamos.sport.domain.trail.TrackId;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class ZipSportBackupFormat implements SportBackupFormat {

    private static final String CONTENTS = "contents.json";
    private static final String TRACKS = "tracks/";
    private static final String TRACK_ENDING = ".gpx";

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
            for (TrackFile trackFile : backup.trackFiles()) {
                zip.putNextEntry(new ZipEntry(TRACKS + trackFile.id().value() + TRACK_ENDING));
                zip.write(trackFile.content());
                zip.closeEntry();
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return bytes.toByteArray();
    }

    @Override
    public SportBackup read(byte[] file) {
        try {
            Map<String, byte[]> entries = entriesOf(file);
            byte[] contents = Optional.ofNullable(entries.get(CONTENTS))
                    .orElseThrow(() -> new SportRuleViolationException(UNREADABLE));
            SportBackupDocument document = objectMapper.readValue(contents, SportBackupDocument.class);
            List<TrackFile> trackFiles = trackFilesIn(entries);
            return Optional.ofNullable(document)
                    .filter(this::isComplete)
                    .map(complete -> sportBackupDocumentMapper.backupOf(complete, trackFiles))
                    .orElseThrow(() -> new SportRuleViolationException(UNREADABLE));
        } catch (IOException
                | JacksonException
                | IllegalArgumentException
                | InvalidSportValueException
                | SportRuleViolationException exception) {
            throw new SportRuleViolationException(UNREADABLE);
        }
    }

    private Map<String, byte[]> entriesOf(byte[] file) throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (isKept(entry)) {
                    entries.put(entry.getName(), zip.readAllBytes());
                }
            }
        }
        return entries;
    }

    private boolean isKept(ZipEntry entry) {
        String name = entry.getName();
        return CONTENTS.equals(name) || (name.startsWith(TRACKS) && name.endsWith(TRACK_ENDING));
    }

    private List<TrackFile> trackFilesIn(Map<String, byte[]> entries) {
        return entries.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(TRACKS))
                .map(entry -> new TrackFile(trackIdOf(entry.getKey()), entry.getValue()))
                .toList();
    }

    private TrackId trackIdOf(String name) {
        String id = name.substring(TRACKS.length(), name.length() - TRACK_ENDING.length());
        return new TrackId(UUID.fromString(id));
    }

    private boolean isComplete(SportBackupDocument document) {
        return document.formatVersion() == SportBackupDocumentMapper.FORMAT_VERSION
                && document.createdAt() != null
                && document.swims() != null
                && document.weights() != null
                && document.bloodPressures() != null;
    }
}
