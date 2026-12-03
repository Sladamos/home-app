package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Isbn;
import java.util.Optional;

public interface CoverSource {

    Optional<FoundCover> coverOf(Isbn isbn);
}
