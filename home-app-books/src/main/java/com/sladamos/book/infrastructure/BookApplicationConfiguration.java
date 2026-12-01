package com.sladamos.book.infrastructure;

import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import com.sladamos.book.infrastructure.cover.SupabaseStorageProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(SupabaseStorageProperties.class)
public class BookApplicationConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public BookDuplicationService bookDuplicationService(BookRepository bookRepository, CoverStorage coverStorage) {
        return new BookDuplicationService(bookRepository, coverStorage);
    }
}
