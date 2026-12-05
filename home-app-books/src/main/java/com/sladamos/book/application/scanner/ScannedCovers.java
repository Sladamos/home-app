package com.sladamos.book.application.scanner;

import java.util.Set;

public record ScannedCovers(Set<String> isbns, boolean forBook) {}
