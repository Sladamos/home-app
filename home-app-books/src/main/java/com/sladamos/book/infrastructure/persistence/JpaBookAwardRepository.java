package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.statistics.AwardChoice;
import com.sladamos.book.domain.statistics.AwardPeriod;
import com.sladamos.book.domain.statistics.AwardedBook;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.BookAwardRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaBookAwardRepository implements BookAwardRepository {

    private final BookAwardJpaEntityRepository bookAwardJpaEntityRepository;

    public JpaBookAwardRepository(BookAwardJpaEntityRepository bookAwardJpaEntityRepository) {
        this.bookAwardJpaEntityRepository = bookAwardJpaEntityRepository;
    }

    @Override
    public Optional<BookAward> find(AwardPeriod period) {
        return bookAwardJpaEntityRepository.findById(period.key()).map(this::toAward);
    }

    @Override
    public List<BookAward> all() {
        return bookAwardJpaEntityRepository.findAll().stream()
                .map(this::toAward)
                .toList();
    }

    @Override
    public void save(BookAward award) {
        String period = award.period().key();
        BookAwardJpaEntity entity =
                bookAwardJpaEntityRepository.findById(period).orElseGet(() -> new BookAwardJpaEntity(period));
        entity.setBookId(award.book().id().value());
        entity.setTitle(award.book().title().value());
        entity.setAuthors(award.book().authors());
        entity.setCoverColor(award.book().coverColor().value());
        entity.setChoice(award.choice().name());
        bookAwardJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(AwardPeriod period) {
        bookAwardJpaEntityRepository.deleteById(period.key());
    }

    private BookAward toAward(BookAwardJpaEntity entity) {
        AwardedBook book = new AwardedBook(
                new BookId(entity.getBookId()),
                new Title(entity.getTitle()),
                entity.getAuthors(),
                new CoverColor(entity.getCoverColor()));
        return new BookAward(new AwardPeriod(entity.getPeriod()), book, AwardChoice.valueOf(entity.getChoice()));
    }
}
