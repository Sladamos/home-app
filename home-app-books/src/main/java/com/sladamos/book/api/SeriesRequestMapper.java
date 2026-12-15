package com.sladamos.book.api;

import com.sladamos.book.api.request.PatchSeriesRequest;
import com.sladamos.book.api.request.PutSeriesRequest;
import com.sladamos.book.application.series.PatchSeriesCommand;
import com.sladamos.book.application.series.PutSeriesCommand;
import com.sladamos.book.application.series.SeriesOrder;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class SeriesRequestMapper {

    public PutSeriesCommand putSeriesCommand(SeriesId id, PutSeriesRequest request) {
        SeriesName name = new SeriesName(request.name());
        List<String> genreNames = request.mainGenres() == null ? List.of() : request.mainGenres();
        Set<Genre> genres = genresOf(genreNames);
        return new PutSeriesCommand(id, name, genres);
    }

    public PatchSeriesCommand patchSeriesCommand(SeriesId id, PatchSeriesRequest request) {
        SeriesName name = request.name() == null ? null : new SeriesName(request.name());
        Set<Genre> genres = request.mainGenres() == null ? null : genresOf(request.mainGenres());
        List<List<BookId>> parts = request.parts() == null ? null : partsOf(request.parts());
        List<BookId> unnumbered = request.unnumbered() == null ? null : unnumberedOf(request.unnumbered());
        SeriesOrder order = new SeriesOrder(parts, unnumbered);
        return new PatchSeriesCommand(id, name, genres, order);
    }

    private List<BookId> unnumberedOf(List<UUID> ids) {
        if (ids.contains(null)) {
            throw new InvalidValueException("book.series.order");
        }
        return ids.stream().map(BookId::new).toList();
    }

    private List<List<BookId>> partsOf(List<List<UUID>> parts) {
        return parts.stream().map(this::bookIdsOf).toList();
    }

    private List<BookId> bookIdsOf(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new InvalidValueException("book.series.order");
        }
        return ids.stream().map(BookId::new).toList();
    }

    private Set<Genre> genresOf(List<String> names) {
        return names.stream().map(Genre::new).collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
