package com.sladamos.book.legacy.functions;

import com.sladamos.book.legacy.dto.PutBookRequest;
import com.sladamos.book.legacy.model.AuthorEntity;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.book.legacy.model.BookEntityBuilder;
import com.sladamos.book.legacy.model.BookStatus;
import com.sladamos.book.legacy.model.GenreEntity;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class RequestToBookFunction implements BiFunction<UUID, PutBookRequest, BookEntity> {
    @Override
    public BookEntity apply(UUID id, PutBookRequest request) {
        return new BookEntityBuilder()
                .id(id)
                .title(request.title())
                .isbn(request.isbn())
                .publisher(request.publisher())
                .description(request.description())
                .pages(request.pages())
                .coverImage(request.coverImage())
                .authors(toAuthors(request.authors()))
                .genres(toGenres(request.genres()))
                .borrowedBy(request.borrowedBy())
                .rating(request.rating())
                .favorite(Boolean.TRUE.equals(request.favorite()))
                .creationDate(LocalDateTime.now())
                .readDate(request.readDate())
                .status(Optional.ofNullable(request.status())
                        .map(BookStatus::valueOf)
                        .orElse(BookStatus.ON_SHELF))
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
