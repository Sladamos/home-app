package com.sladamos.flat.infrastructure.backup;

import com.sladamos.flat.application.backup.FlatBackup;
import com.sladamos.flat.application.backup.FlatBackupFormat;
import com.sladamos.flat.application.backup.FlatContents;
import com.sladamos.flat.application.backup.FlatPhotoFiles;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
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
public class ZipFlatBackupFormat implements FlatBackupFormat {

    private static final String MODULE = "flat";

    private static final String DOCUMENT = "flat.json";

    private static final String PHOTOS = "photos/";

    private final JsonMapper jsonMapper;

    public ZipFlatBackupFormat(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public byte[] write(FlatBackup backup) {
        FlatBackupDocument document = new FlatBackupDocument(
                MODULE, backup.createdAt(), backup.contents().tables());
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(file)) {
            zip.putNextEntry(new ZipEntry(DOCUMENT));
            zip.write(jsonMapper.writeValueAsBytes(document));
            for (Map.Entry<String, byte[]> photo :
                    backup.photos().contentById().entrySet()) {
                zip.putNextEntry(new ZipEntry(PHOTOS + photo.getKey()));
                zip.write(photo.getValue());
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return file.toByteArray();
    }

    @Override
    public FlatBackup read(byte[] file) {
        Map<String, byte[]> entries = entriesOf(file);
        FlatBackupDocument document = documentOf(entries);
        Map<String, byte[]> photos = new HashMap<>();
        entries.forEach((name, content) -> {
            if (name.startsWith(PHOTOS)) {
                photos.put(name.substring(PHOTOS.length()), content);
            }
        });
        return new FlatBackup(
                document.createdAt(), new FlatContents(document.tables()), new FlatPhotoFiles(photos));
    }

    private Map<String, byte[]> entriesOf(byte[] file) {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                entries.put(entry.getName(), zip.readAllBytes());
            }
        } catch (IOException exception) {
            throw new FlatRuleViolationException("flat.backup.format");
        }
        return entries;
    }

    private FlatBackupDocument documentOf(Map<String, byte[]> entries) {
        byte[] json = entries.getOrDefault(DOCUMENT, new byte[0]);
        try {
            FlatBackupDocument document = jsonMapper.readValue(json, FlatBackupDocument.class);
            if (MODULE.equals(document.module()) && document.createdAt() != null && document.tables() != null) {
                return document;
            }
        } catch (JacksonException exception) {
            throw new FlatRuleViolationException("flat.backup.format");
        }
        throw new FlatRuleViolationException("flat.backup.format");
    }
}
