package com.sladamos.organizer.infrastructure.manual;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.ManualContent;
import com.sladamos.organizer.domain.equipment.ManualFile;
import com.sladamos.organizer.domain.equipment.ManualLink;
import com.sladamos.organizer.domain.equipment.ManualName;
import com.sladamos.organizer.domain.equipment.ManualOrigin;
import com.sladamos.organizer.domain.equipment.ManualStorage;
import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalManuals implements ManualStorage {

    private static final String UNAVAILABLE = "organizer.manual.storage";
    private static final String ADDED_FILE = "added.pdf";
    private static final String ADDED_NAME = "added.txt";
    private static final int LINK_MARK_LENGTH = 16;

    private final Path folder;

    public LocalManuals(@Value("${home-app.organizer.manuals.directory}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void store(Equipment equipment, ManualFile file) {
        byte[] content = file.content().bytes();
        try {
            if (file.origin() == ManualOrigin.ADDED) {
                byte[] name = file.name().value().getBytes(StandardCharsets.UTF_8);
                write(folderOf(equipment.id()).resolve(ADDED_NAME), name);
                write(folderOf(equipment.id()).resolve(ADDED_FILE), content);
                return;
            }
            Optional<Path> downloaded = downloadedFileOf(equipment);
            if (downloaded.isPresent()) {
                write(downloaded.get(), content);
            }
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    @Override
    public Optional<ManualName> nameOf(Equipment equipment) {
        if (Files.exists(folderOf(equipment.id()).resolve(ADDED_FILE))) {
            return Optional.of(addedName(equipment.id()));
        }
        return downloadedFileOf(equipment)
                .filter(Files::exists)
                .flatMap(file -> equipment.manualLink())
                .map(ManualLink::fileName);
    }

    @Override
    public Optional<ManualFile> load(Equipment equipment) {
        Path added = folderOf(equipment.id()).resolve(ADDED_FILE);
        if (Files.exists(added)) {
            ManualContent content = read(added);
            return Optional.of(new ManualFile(addedName(equipment.id()), ManualOrigin.ADDED, content));
        }
        return nameOf(equipment)
                .flatMap(name -> downloadedFileOf(equipment)
                        .map(this::read)
                        .map(content -> new ManualFile(name, ManualOrigin.DOWNLOADED, content)));
    }

    @Override
    public void remove(EquipmentId equipmentId) {
        Path ownFolder = folderOf(equipmentId);
        if (!Files.exists(ownFolder)) {
            return;
        }
        try (Stream<Path> files = Files.walk(ownFolder)) {
            List<Path> fromTheDeepest = files.sorted(Comparator.reverseOrder()).toList();
            for (Path file : fromTheDeepest) {
                Files.delete(file);
            }
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    private Path folderOf(EquipmentId equipmentId) {
        return folder.resolve(equipmentId.value().toString());
    }

    private Optional<Path> downloadedFileOf(Equipment equipment) {
        return equipment.manualLink().map(link -> folderOf(equipment.id()).resolve("link-" + markOf(link) + ".pdf"));
    }

    private String markOf(ManualLink link) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256").digest(link.value().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, LINK_MARK_LENGTH);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ManualName addedName(EquipmentId equipmentId) {
        Path name = folderOf(equipmentId).resolve(ADDED_NAME);
        try {
            return new ManualName(Files.readString(name));
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    private ManualContent read(Path file) {
        try {
            return new ManualContent(Files.readAllBytes(file));
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    private void write(Path file, byte[] content) throws IOException {
        Files.createDirectories(file.getParent());
        Path unfinished = file.resolveSibling(file.getFileName() + ".part");
        Files.write(unfinished, content);
        Files.move(unfinished, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
