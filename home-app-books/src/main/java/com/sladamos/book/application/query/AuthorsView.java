package com.sladamos.book.application.query;

import com.sladamos.book.domain.details.Authorship;
import java.util.List;

public record AuthorsView(Authorship authorship, List<String> names) {}
