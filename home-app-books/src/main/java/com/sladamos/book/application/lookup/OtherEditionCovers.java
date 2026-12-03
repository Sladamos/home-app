package com.sladamos.book.application.lookup;

import java.util.List;
import java.util.Optional;

public interface OtherEditionCovers {

    List<String> coverIdsOf(EditionTitle editionTitle);

    boolean knows(String coverId);

    Optional<FoundCover> coverOf(String coverId);
}
