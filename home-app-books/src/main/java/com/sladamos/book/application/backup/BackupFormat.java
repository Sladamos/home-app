package com.sladamos.book.application.backup;

import java.io.InputStream;
import java.io.OutputStream;

public interface BackupFormat {

    void write(BackedUpLibrary library, OutputStream output);

    BackedUpLibrary read(InputStream input);
}
