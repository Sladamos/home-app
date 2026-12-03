package com.sladamos.book.api;

import com.sladamos.book.api.request.IsbnCandidatesRequest;
import com.sladamos.book.application.lookup.IsbnCandidatesQuery;
import com.sladamos.book.domain.details.Title;
import org.springframework.stereotype.Component;

@Component
public class BookLookupRequestMapper {

    public IsbnCandidatesQuery isbnCandidatesQuery(IsbnCandidatesRequest request) {
        Title title = new Title(request.title());
        return new IsbnCandidatesQuery(title, request.author(), request.publisher(), request.year());
    }
}
