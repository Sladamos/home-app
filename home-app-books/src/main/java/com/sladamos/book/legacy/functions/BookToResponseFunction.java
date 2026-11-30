package com.sladamos.book.legacy.functions;

import com.sladamos.book.legacy.dto.GetBookResponse;
import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.GenreEntity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class BookToResponseFunction implements Function<BookEntity, GetBookResponse> {

    @Override
    public GetBookResponse apply(BookEntity book) {
        return new GetBookResponse(
                book.getId(),
                book.getTitle(),
                book.getIsbn(),
                book.getPublisher(),
                book.getDescription(),
                book.getBorrowedBy(),
                Optional.ofNullable(book.getStatus()).map(Enum::name).orElse(null),
                book.getPages(),
                book.getRating(),
                book.isFavorite(),
                book.getCreationDate(),
                book.getModificationDate(),
                book.getReadDate(),
                names(book.getAuthors(), AuthorEntity::getName),
                names(book.getGenres(), GenreEntity::getName),
                book.getCoverImage());
    }

    private <T> List<String> names(Set<T> items, Function<T, String> name) {
        return Optional.ofNullable(items).orElse(Set.of()).stream().map(name).toList();
    }
}
