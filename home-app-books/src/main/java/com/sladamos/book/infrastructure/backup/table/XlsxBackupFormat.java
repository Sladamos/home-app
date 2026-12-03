package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.BackedUpLibrary;
import com.sladamos.book.application.backup.BackupFormat;
import com.sladamos.book.application.backup.LibraryExport;
import com.sladamos.book.application.backup.LibraryFileFormat;
import com.sladamos.book.application.backup.TableLanguage;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.infrastructure.backup.ZipEntryNames;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.dhatim.fastexcel.reader.Cell;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;
import org.springframework.stereotype.Component;

@Component
public class XlsxBackupFormat implements BackupFormat {

    private static final String WORKBOOK_ENTRY = "xl/workbook.xml";

    private static final String APPLICATION_NAME = "HomeAppBooks";

    private static final String APPLICATION_VERSION = "1.1";

    private static final double COLUMN_WIDTH = 18;

    private final ZipEntryNames zipEntryNames;

    private final LibraryTableReader libraryTableReader;

    private final LibraryTableWriter libraryTableWriter;

    public XlsxBackupFormat(
            ZipEntryNames zipEntryNames, LibraryTableReader libraryTableReader, LibraryTableWriter libraryTableWriter) {
        this.zipEntryNames = zipEntryNames;
        this.libraryTableReader = libraryTableReader;
        this.libraryTableWriter = libraryTableWriter;
    }

    @Override
    public LibraryFileFormat format() {
        return LibraryFileFormat.XLSX;
    }

    @Override
    public boolean reads(byte[] file) {
        return zipEntryNames.containsEntry(file, WORKBOOK_ENTRY);
    }

    @Override
    public void write(LibraryExport export, OutputStream output) {
        List<List<String>> rows = libraryTableWriter.rowsOf(export);
        String sheetName = export.language() == TableLanguage.PL ? "Książki" : "Books";
        try {
            Workbook workbook = new Workbook(output, APPLICATION_NAME, APPLICATION_VERSION);
            Worksheet worksheet = workbook.newWorksheet(sheetName);
            for (int row = 0; row < rows.size(); row++) {
                List<String> cells = rows.get(row);
                for (int column = 0; column < cells.size(); column++) {
                    worksheet.value(row, column, cells.get(column));
                }
            }
            int columns = rows.getFirst().size();
            for (int column = 0; column < columns; column++) {
                worksheet.width(column, COLUMN_WIDTH);
                worksheet.style(0, column).bold().set();
            }
            worksheet.freezePane(0, 1);
            workbook.finish();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public BackedUpLibrary read(byte[] file) {
        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(file))) {
            List<Sheet> sheets = workbook.getSheets().toList();
            for (Sheet sheet : sheets) {
                List<List<String>> grid = gridOf(sheet);
                if (libraryTableReader.hasLibraryHeader(grid)) {
                    return libraryTableReader.read(grid);
                }
            }
        } catch (InvalidValueException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new InvalidValueException("book.backup.format");
        }
        throw new InvalidValueException("book.backup.format");
    }

    private List<List<String>> gridOf(Sheet sheet) throws IOException {
        List<List<String>> grid = new ArrayList<>();
        for (Row row : sheet.read()) {
            while (grid.size() < row.getRowNum() - 1) {
                grid.add(List.of());
            }
            List<String> cells = new ArrayList<>();
            for (int column = 0; column < row.getCellCount(); column++) {
                cells.add(textOf(row.getCell(column)));
            }
            grid.add(cells);
        }
        return grid;
    }

    private String textOf(Cell cell) {
        if (cell == null || cell.getType() == CellType.EMPTY) {
            return "";
        }
        if (cell.getType() == CellType.NUMBER) {
            return cell.getRawValue();
        }
        return cell.getText();
    }
}
