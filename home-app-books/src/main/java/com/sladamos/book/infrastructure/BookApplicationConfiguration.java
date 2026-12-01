package com.sladamos.book.infrastructure;

import com.sladamos.book.application.BookArchiveFormat;
import com.sladamos.book.application.BookArchiveService;
import com.sladamos.book.application.BookCatalogService;
import com.sladamos.book.application.BookLendingService;
import com.sladamos.book.application.BookReadingService;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class BookApplicationConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public BookDuplicationService bookDuplicationService(CoverStorage coverStorage) {
        return new BookDuplicationService(coverStorage);
    }

    @Bean
    public BookCatalogService bookCatalogService(
            BookRepository bookRepository,
            CoverStorage coverStorage,
            BookDuplicationService bookDuplicationService,
            Clock clock) {
        return new BookCatalogService(bookRepository, coverStorage, bookDuplicationService, clock);
    }

    @Bean
    public BookArchiveService bookArchiveService(
            BookRepository bookRepository,
            CoverStorage coverStorage,
            BookArchiveFormat bookArchiveFormat,
            Clock clock) {
        return new BookArchiveService(bookRepository, coverStorage, bookArchiveFormat, clock);
    }

    @Bean
    public BookLendingService bookLendingService(BookRepository bookRepository) {
        return new BookLendingService(bookRepository);
    }

    @Bean
    public BookReadingService bookReadingService(BookRepository bookRepository) {
        return new BookReadingService(bookRepository);
    }
}
