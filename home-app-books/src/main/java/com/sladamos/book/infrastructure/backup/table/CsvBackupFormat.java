package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.BackedUpLibrary;
import com.sladamos.book.application.backup.BackupFormat;
import com.sladamos.book.application.backup.LibraryExport;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.infrastructure.backup.ZipEntryNames;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CsvBackupFormat implements BackupFormat {

    private final ZipEntryNames zipEntryNames;

    private final CsvText csvText;

    private final LibraryTableReader libraryTableReader;

    private final LibraryTableWriter libraryTableWriter;

    public CsvBackupFormat(
            ZipEntryNames zipEntryNames,
            CsvText csvText,
            LibraryTableReader libraryTableReader,
            LibraryTableWriter libraryTableWriter) {
        this.zipEntryNames = zipEntryNames;
        this.csvText = csvText;
        this.libraryTableReader = libraryTableReader;
        this.libraryTableWriter = libraryTableWriter;
    }

    @Override
    public LibraryFileFormat format() {
        return LibraryFileFormat.CSV;
    }

    @Override
    public boolean reads(byte[] file) {
        if (zipEntryNames.looksLikeZip(file)) {
            return false;
        }
        List<List<String>> rows = csvText.rowsOf(csvText.decoded(file));
        return libraryTableReader.hasLibraryHeader(rows);
    }

    @Override
    public void write(LibraryExport export, OutputStream output) {
        List<List<String>> rows = libraryTableWriter.rowsOf(export);
        try {
            output.write(csvText.textOf(rows).getBytes(StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public BackedUpLibrary read(byte[] file) {
        List<List<String>> rows = csvText.rowsOf(csvText.decoded(file));
        return libraryTableReader.read(rows);
    }
}
