package com.sladamos.trips.infrastructure.backup;

import com.sladamos.trips.application.backup.TripsBackup;
import com.sladamos.trips.application.backup.TripsBackupFormat;
import com.sladamos.trips.application.backup.TripsContents;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ZipTripsBackupFormat implements TripsBackupFormat {

    private static final String MODULE = "trips";

    private static final String DOCUMENT = MODULE + ".json";

    private final JsonMapper jsonMapper;

    public ZipTripsBackupFormat(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public byte[] write(TripsBackup backup) {
        TripsBackupDocument document = new TripsBackupDocument(
                MODULE, backup.createdAt(), backup.contents().tables());
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(file)) {
            zip.putNextEntry(new ZipEntry(DOCUMENT));
            zip.write(jsonMapper.writeValueAsBytes(document));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return file.toByteArray();
    }

    @Override
    public TripsBackup read(byte[] file) {
        Map<String, byte[]> entries = entriesOf(file);
        TripsBackupDocument document = documentOf(entries);
        return new TripsBackup(document.createdAt(), new TripsContents(document.tables()));
    }

    private Map<String, byte[]> entriesOf(byte[] file) {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                entries.put(entry.getName(), zip.readAllBytes());
            }
        } catch (IOException exception) {
            throw new TripsRuleViolationException("trips.backup.format");
        }
        return entries;
    }

    private TripsBackupDocument documentOf(Map<String, byte[]> entries) {
        byte[] json = entries.getOrDefault(DOCUMENT, new byte[0]);
        try {
            TripsBackupDocument document = jsonMapper.readValue(json, TripsBackupDocument.class);
            if (MODULE.equals(document.module()) && document.createdAt() != null && document.tables() != null) {
                return document;
            }
        } catch (JacksonException exception) {
            throw new TripsRuleViolationException("trips.backup.format");
        }
        throw new TripsRuleViolationException("trips.backup.format");
    }
}
