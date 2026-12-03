package com.sladamos.book.application.backup;

import java.io.OutputStream;

public interface BackupFormat {

    LibraryFileFormat format();

    boolean reads(byte[] file);

    void write(LibraryExport export, OutputStream output);

    BackedUpLibrary read(byte[] file);
}
