package com.sladamos.book.application.lookup;

import java.time.Instant;
import java.util.Optional;

public record RememberedLookup(BookLookup lookup, Optional<FoundCover> cover, Instant until) {}
