package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.statistics.BookAward;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class AwardedBookCheck {

    private final BookRepository bookRepository;

    public AwardedBookCheck(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public boolean stillReadThen(BookAward award, ReadingLog log) {
        BookId awardedId = award.book().id();
        Optional<Book> book = bookRepository.findById(awardedId);
        if (book.isEmpty() || book.get().isInTrash()) {
            return true;
        }
        return log.all().stream()
                .filter(read -> read.book().id().equals(awardedId))
                .anyMatch(read -> award.period().covers(read.finishedOn()));
    }
}
