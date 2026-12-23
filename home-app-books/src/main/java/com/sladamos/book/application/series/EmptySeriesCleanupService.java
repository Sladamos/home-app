package com.sladamos.book.application.series;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmptySeriesCleanupService {

    private final SeriesRepository seriesRepository;
    private final BookRepository bookRepository;

    public EmptySeriesCleanupService(SeriesRepository seriesRepository, BookRepository bookRepository) {
        this.seriesRepository = seriesRepository;
        this.bookRepository = bookRepository;
    }

    public Optional<SeriesId> seriesOf(Book book) {
        return book.series().map(SeriesPlacement::series);
    }

    public void removeIfEmpty(Optional<SeriesId> series) {
        if (series.isEmpty()) {
            return;
        }
        SeriesId id = series.get();
        List<Book> books = bookRepository.inSeries(id);
        if (books.isEmpty()) {
            seriesRepository.remove(id);
        }
    }
}
