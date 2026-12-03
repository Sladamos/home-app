package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.GenreKey;
import java.util.Optional;

public interface GenreDictionary {

    Optional<String> entryFor(GenreKey key);
}
