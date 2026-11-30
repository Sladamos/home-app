package com.sladamos.book.functions;

import com.sladamos.book.dto.GetBooksResponse;
import com.sladamos.book.model.AuthorEntity;
import com.sladamos.book.model.BookEntity;
import com.sladamos.book.model.GenreEntity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class BooksToResponseFunction implements Function<List<BookEntity>, GetBooksResponse> {

    @Override
    public GetBooksResponse apply(List<BookEntity> books) {
        return new GetBooksResponse(
                books.stream().map(BooksToResponseFunction::toBook).toList());
    }

    private static GetBooksResponse.Book toBook(BookEntity book) {
        return new GetBooksResponse.Book(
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

    private static <T> List<String> names(Set<T> items, Function<T, String> name) {
        return Optional.ofNullable(items).orElse(Set.of()).stream().map(name).toList();
    }
}
