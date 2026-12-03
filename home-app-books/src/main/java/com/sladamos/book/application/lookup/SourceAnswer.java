package com.sladamos.book.application.lookup;

import java.util.Optional;

public record SourceAnswer(LookupSource source, LookupStatus status, Optional<FoundEdition> edition) {}
