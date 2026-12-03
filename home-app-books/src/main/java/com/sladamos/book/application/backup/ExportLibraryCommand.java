package com.sladamos.book.application.backup;

public record ExportLibraryCommand(LibraryFileFormat format, TableLanguage language) {}
