package com.sladamos.book.application.publisher;

import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.domain.details.PublisherRepository;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PublisherService {

    private static final Locale POLISH = Locale.forLanguageTag("pl");

    private final BookQueries bookQueries;
    private final PublisherRepository publisherRepository;

    public PublisherService(BookQueries bookQueries, PublisherRepository publisherRepository) {
        this.bookQueries = bookQueries;
        this.publisherRepository = publisherRepository;
    }

    @Transactional(readOnly = true)
    public List<PublisherView> usage() {
        List<BookSummary> shelf = bookQueries.shelf();
        Map<String, Long> booksByPublisher = shelf.stream()
                .map(book -> book.details().edition().publisher())
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Comparator<PublisherView> byName = Comparator.comparing(PublisherView::name, Collator.getInstance(POLISH));
        return booksByPublisher.entrySet().stream()
                .map(entry -> new PublisherView(entry.getKey(), entry.getValue()))
                .sorted(byName)
                .toList();
    }

    public void rename(RenamePublisherCommand command) {
        publisherRepository.rename(command.from(), command.to());
    }
}
