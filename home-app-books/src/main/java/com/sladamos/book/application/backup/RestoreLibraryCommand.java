package com.sladamos.book.application.backup;

import java.io.InputStream;

public record RestoreLibraryCommand(InputStream archive) {}
