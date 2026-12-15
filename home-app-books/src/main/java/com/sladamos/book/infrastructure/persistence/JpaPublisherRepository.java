package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.PublisherRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPublisherRepository implements PublisherRepository {

    private final BookJpaEntityRepository bookJpaEntityRepository;

    public JpaPublisherRepository(BookJpaEntityRepository bookJpaEntityRepository) {
        this.bookJpaEntityRepository = bookJpaEntityRepository;
    }

    @Override
    public void rename(Publisher from, Publisher to) {
        List<BookJpaEntity> books = bookJpaEntityRepository.findAllByPublisher(from.name());
        books.forEach(book -> book.setPublisher(to.name()));
    }
}
