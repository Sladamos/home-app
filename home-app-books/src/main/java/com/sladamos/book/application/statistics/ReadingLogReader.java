package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ReadingLogReader {

    private final BookRepository bookRepository;

    private final ReadingTimeSettingsService readingTimeSettingsService;

    public ReadingLogReader(BookRepository bookRepository, ReadingTimeSettingsService readingTimeSettingsService) {
        this.bookRepository = bookRepository;
        this.readingTimeSettingsService = readingTimeSettingsService;
    }

    public ReadingLog read() {
        ReadingTimeEstimate estimate = readingTimeSettingsService.estimate();
        List<Book> library = bookRepository.all();
        List<ReadBook> finished = library.stream()
                .filter(book -> !book.isInTrash())
                .filter(book -> book.reading().status() == ReadingStatus.FINISHED)
                .flatMap(book -> readBook(book, estimate).stream())
                .toList();
        return new ReadingLog(finished);
    }

    private Optional<ReadBook> readBook(Book book, ReadingTimeEstimate estimate) {
        Optional<ReadDate> finishedOn = book.reading().finishedOn();
        return finishedOn.map(date -> new ReadBook(book, date.value(), estimate.minutes(book)));
    }
}
