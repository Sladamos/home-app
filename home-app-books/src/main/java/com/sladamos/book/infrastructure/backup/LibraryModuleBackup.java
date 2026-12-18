package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.application.backup.ExportLibraryCommand;
import com.sladamos.book.application.backup.LibraryBackupService;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class LibraryModuleBackup implements ModuleBackup {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final LibraryBackupService libraryBackupService;
    private final Clock clock;

    public LibraryModuleBackup(LibraryBackupService libraryBackupService, Clock clock) {
        this.libraryBackupService = libraryBackupService;
        this.clock = clock;
    }

    @Override
    public String moduleId() {
        return "books";
    }

    @Override
    public ModuleBackupFile create() {
        LocalDateTime now = LocalDateTime.now(clock);
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        ExportLibraryCommand everything = new ExportLibraryCommand(LibraryFileFormat.ZIP, TableLanguage.EN);
        libraryBackupService.export(everything, content);
        return new ModuleBackupFile("books-" + FILE_TIME.format(now) + ".zip", content.toByteArray());
    }
}
