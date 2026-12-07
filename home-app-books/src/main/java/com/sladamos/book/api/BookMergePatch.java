package com.sladamos.book.api;

import com.sladamos.book.api.request.BookCopyRequest;
import com.sladamos.book.api.request.BookDetailsRequest;
import com.sladamos.book.api.request.BookEditionRequest;
import com.sladamos.book.api.request.BookReadingRequest;
import com.sladamos.book.api.request.BookSeriesRequest;
import com.sladamos.book.api.request.PatchBookRequest;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.SeriesPlacementView;
import com.sladamos.book.domain.exception.InvalidValueException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class BookMergePatch {

    private static final String UNREADABLE_PATCH = "book.validation.query";

    private final ObjectMapper objectMapper;
    private final JsonMergePatch jsonMergePatch;

    public BookMergePatch(ObjectMapper objectMapper, JsonMergePatch jsonMergePatch) {
        this.objectMapper = objectMapper;
        this.jsonMergePatch = jsonMergePatch;
    }

    public PatchBookRequest applied(BookView current, JsonNode patch) {
        PatchBookRequest currentRequest = requestOf(current);
        JsonNode currentTree = objectMapper.valueToTree(currentRequest);
        JsonNode merged = jsonMergePatch.applied(currentTree, patch);
        try {
            return objectMapper.treeToValue(merged, PatchBookRequest.class);
        } catch (JacksonException unreadable) {
            throw new InvalidValueException(UNREADABLE_PATCH);
        }
    }

    private PatchBookRequest requestOf(BookView book) {
        return new PatchBookRequest(
                book.title(),
                book.authors().authorship(),
                book.authors().names(),
                detailsOf(book.details()),
                copyOf(book.copy()),
                readingOf(book.reading()));
    }

    private BookDetailsRequest detailsOf(DetailsView details) {
        return new BookDetailsRequest(
                details.genres(),
                details.description(),
                details.rating(),
                details.favorite(),
                details.coverColor(),
                editionOf(details.edition()),
                seriesOf(details.series()));
    }

    private BookEditionRequest editionOf(EditionView edition) {
        if (edition == null) {
            return null;
        }
        return new BookEditionRequest(
                edition.isbn(),
                edition.publisher(),
                edition.publicationYear(),
                edition.publicationDate(),
                edition.binding(),
                edition.language(),
                edition.pageCount(),
                edition.filmCover(),
                edition.volumeNumber(),
                edition.volumeCount());
    }

    private BookSeriesRequest seriesOf(SeriesPlacementView series) {
        if (series == null) {
            return null;
        }
        return new BookSeriesRequest(series.id(), series.slot(), series.part());
    }

    private BookCopyRequest copyOf(CopyView copy) {
        return new BookCopyRequest(copy.status(), copy.person(), copy.since());
    }

    private BookReadingRequest readingOf(ReadingView reading) {
        return new BookReadingRequest(reading.status(), reading.finishedOn());
    }
}
