package com.sladamos.book.application.backup;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

public interface BackupFormat {

    void write(List<BackedUpBook> books, OutputStream output);

    List<BackedUpBook> read(InputStream input);
}
