package com.sladamos.book.application.backup;

import java.io.InputStream;
import java.io.OutputStream;

public interface BookArchiveFormat {

    void write(BookArchive archive, OutputStream output);

    BookArchive read(InputStream input);
}
