package com.sladamos.book.application.shelf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BookShelfPageQueryTest {

    private final BookShelfFilter allBooks = new BookShelfFilter(BookShelf.ALL);

    @Test
    void shouldStripSearchTextAndTreatMissingTextAsEmpty() {
        BookShelfFilter withText = new BookShelfFilter(BookShelf.ALL, null, "  prus ", null, null, null, null);
        BookShelfFilter withoutText = new BookShelfFilter(BookShelf.ALL, null, null, null, null, null, null);

        assertThat(withText.text()).isEqualTo("prus");
        assertThat(withoutText.text()).isEmpty();
    }

    @Test
    void shouldAcceptPageSizeUpToLimit() {
        BookShelfPageQuery query = new BookShelfPageQuery(allBooks, BookShelfSort.TITLE, 3, 100);

        assertThat(query.size()).isEqualTo(100);
    }

    @Test
    void shouldRejectMissingShelfOrSort() {
        assertThatThrownBy(() -> new BookShelfFilter(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.shelf");
        assertThatThrownBy(() -> new BookShelfPageQuery(null, BookShelfSort.TITLE, 0, 12))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.shelf");
        assertThatThrownBy(() -> new BookShelfPageQuery(allBooks, null, 0, 12))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.sort");
    }

    @ParameterizedTest
    @CsvSource({"-1, 12, book.validation.page", "0, 0, book.validation.pageSize", "0, 1001, book.validation.pageSize"})
    void shouldRejectWrongPaging(int page, int size, String messageKey) {
        assertThatThrownBy(() -> new BookShelfPageQuery(allBooks, BookShelfSort.TITLE, page, size))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage(messageKey);
    }
}
