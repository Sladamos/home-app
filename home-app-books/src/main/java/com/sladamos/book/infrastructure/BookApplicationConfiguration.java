package com.sladamos.book.infrastructure;

import com.sladamos.book.application.scanner.PhoneAppDownload;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import com.sladamos.book.infrastructure.cover.S3StorageProperties;
import com.sladamos.book.infrastructure.lookup.LookupProperties;
import com.sladamos.book.infrastructure.scanner.ScannerProperties;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({S3StorageProperties.class, LookupProperties.class, ScannerProperties.class})
public class BookApplicationConfiguration {

    @Bean
    public Clock clock(@Value("${books.clock.offset}") Duration offset) {
        Clock systemClock = Clock.systemDefaultZone();
        return Clock.offset(systemClock, offset);
    }

    @Bean
    public BookDuplicationService bookDuplicationService(BookRepository bookRepository, CoverStorage coverStorage) {
        return new BookDuplicationService(bookRepository, coverStorage);
    }

    @Bean
    public PhoneAppDownload phoneAppDownload(ScannerProperties scannerProperties) {
        return new PhoneAppDownload(scannerProperties.phoneApp());
    }
}
