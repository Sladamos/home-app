package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.Description;
import com.sladamos.book.domain.Genre;
import com.sladamos.book.domain.Isbn;
import com.sladamos.book.domain.PageCount;
import com.sladamos.book.domain.Publisher;
import com.sladamos.book.domain.Rating;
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
