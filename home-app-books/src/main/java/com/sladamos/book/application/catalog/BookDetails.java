package com.sladamos.book.application.catalog;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import java.util.Set;

public record BookDetails(
        Set<Genre> genres,
        Isbn isbn,
        Description description,
        Publisher publisher,
        PageCount pageCount,
        Rating rating,
        boolean favorite) {

    public void applyTo(Book book) {
        book.changeGenres(genres);
        book.changeIsbn(isbn);
        book.describe(description);
        book.changePublisher(publisher);
        book.changePageCount(pageCount);
        book.rate(rating);
        if (favorite) {
            book.markFavorite();
        } else {
            book.unmarkFavorite();
        }
    }
}
