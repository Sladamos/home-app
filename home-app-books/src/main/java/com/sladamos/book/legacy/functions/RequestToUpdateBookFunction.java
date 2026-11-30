package com.sladamos.book.legacy.functions;

import com.sladamos.book.legacy.dto.PatchBookRequest;
import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.model.BookStatus;
import com.sladamos.book.legacy.model.GenreEntity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class RequestToUpdateBookFunction implements BiFunction<BookEntity, PatchBookRequest, BookEntity> {

    @Override
    public BookEntity apply(BookEntity entity, PatchBookRequest patchBookRequest) {
        return new BookEntityBuilder()
                .id(entity.getId())
                .title(Optional.ofNullable(patchBookRequest.title()).orElse(entity.getTitle()))
                .isbn(Optional.ofNullable(patchBookRequest.isbn()).orElse(entity.getIsbn()))
                .publisher(Optional.ofNullable(patchBookRequest.publisher()).orElse(entity.getPublisher()))
                .description(Optional.ofNullable(patchBookRequest.description()).orElse(entity.getDescription()))
                .pages(Optional.ofNullable(patchBookRequest.pages()).orElse(entity.getPages()))
                .coverImage(Optional.ofNullable(patchBookRequest.coverImage()).orElse(entity.getCoverImage()))
                .authors(Optional.ofNullable(patchBookRequest.authors())
                        .map(this::toAuthors)
                        .orElse(entity.getAuthors()))
                .genres(Optional.ofNullable(patchBookRequest.genres())
                        .map(this::toGenres)
                        .orElse(entity.getGenres()))
                .borrowedBy(Optional.ofNullable(patchBookRequest.borrowedBy()).orElse(entity.getBorrowedBy()))
                .rating(Optional.ofNullable(patchBookRequest.rating()).orElse(entity.getRating()))
                .favorite(Optional.ofNullable(patchBookRequest.favorite()).orElse(entity.isFavorite()))
                .creationDate(entity.getCreationDate())
                .readDate(Optional.ofNullable(patchBookRequest.readDate()).orElse(entity.getReadDate()))
                .status(Optional.ofNullable(patchBookRequest.status())
                        .map(BookStatus::valueOf)
                        .orElse(entity.getStatus()))
                .build();
    }

    private Set<AuthorEntity> toAuthors(List<String> names) {
        if (names == null) return Set.of();
        return names.stream()
                .filter(n -> n != null && !n.isBlank())
                .map(AuthorEntity::new)
                .collect(Collectors.toSet());
    }

    private Set<GenreEntity> toGenres(List<String> names) {
        if (names == null) return Set.of();
        return names.stream()
                .filter(n -> n != null && !n.isBlank())
                .map(GenreEntity::new)
                .collect(Collectors.toSet());
    }
}
