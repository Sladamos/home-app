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
        return GetBooksResponse.builder()
                .books(books.stream()
                        .map(book -> GetBooksResponse.Book.builder()
                                .id(book.getId())
                                .title(book.getTitle())
                                .isbn(book.getIsbn())
                                .publisher(book.getPublisher())
                                .authors(Optional.ofNullable(book.getAuthors()).orElse(Set.of()).stream()
                                        .map(AuthorEntity::getName)
                                        .toList())
                                .pages(book.getPages())
                                .coverImage(book.getCoverImage())
                                .description(book.getDescription())
                                .genres(Optional.ofNullable(book.getGenres()).orElse(Set.of()).stream()
                                        .map(GenreEntity::getName)
                                        .toList())
                                .borrowedBy(book.getBorrowedBy())
                                .rating(book.getRating())
                                .favorite(book.isFavorite())
                                .creationDate(book.getCreationDate())
                                .modificationDate(book.getModificationDate())
                                .readDate(book.getReadDate())
                                .status(Optional.ofNullable(book.getStatus())
                                        .map(Enum::name)
                                        .orElse(null))
                                .build())
                        .toList())
                .build();
    }
}
