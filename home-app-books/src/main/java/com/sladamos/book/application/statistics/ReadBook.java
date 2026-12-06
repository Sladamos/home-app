package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Volume;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.UUID;
import java.util.stream.Collectors;

public record ReadBook(Book book, LocalDate finishedOn, long minutes) {

    public int pages() {
        PageCount pageCount = book.edition().pageCount();
        return pageCount == null ? 0 : pageCount.value();
    }

    public boolean hasPages() {
        return book.edition().pageCount() != null;
    }

    public int rating() {
        return book.rating().map(Rating::value).orElse(0);
    }

    public String title() {
        return book.title().value();
    }

    public String authors() {
        return book.authors().names().stream().map(AuthorName::value).sorted().collect(Collectors.joining(", "));
    }

    public Year year() {
        return Year.from(finishedOn);
    }

    public YearMonth month() {
        return YearMonth.from(finishedOn);
    }

    public ReadBookView view() {
        UUID coverId = book.cover().map(CoverId::value).orElse(null);
        Integer pageCount = hasPages() ? pages() : null;
        Integer stars = rating() == 0 ? null : rating();
        Volume volume = book.edition().volume();
        return new ReadBookView(
                book.id().value(),
                title(),
                authors(),
                coverId,
                book.coverColor().value(),
                pageCount,
                stars,
                finishedOn,
                minutes,
                volume == null ? null : volume.number(),
                volume == null ? null : volume.count());
    }
}
