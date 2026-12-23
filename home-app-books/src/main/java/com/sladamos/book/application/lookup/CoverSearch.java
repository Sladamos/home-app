package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Isbn;
import java.util.List;

public record CoverSearch(Isbn isbn, List<SourceEdition> editions, EditionTitle editionTitle) {}
