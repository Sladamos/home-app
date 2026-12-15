package com.sladamos.book.domain.series;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SeriesPositionTest {

    private static Stream<Arguments> invalidPositions() {
        return Stream.of(
                Arguments.of(SeriesSlot.PART, null),
                Arguments.of(SeriesSlot.PART, 0),
                Arguments.of(SeriesSlot.PART, 1000),
                Arguments.of(SeriesSlot.EXTRA_AFTER_PART, null),
                Arguments.of(SeriesSlot.EXTRA_BEFORE_FIRST, 1),
                Arguments.of(SeriesSlot.EXTRA_AT_END, 2),
                Arguments.of(SeriesSlot.UNNUMBERED, 3),
                Arguments.of(null, null));
    }

    @ParameterizedTest
    @MethodSource("invalidPositions")
    void shouldRejectPartThatDoesNotFitTheSlot(SeriesSlot slot, Integer part) {
        assertThatThrownBy(() -> new SeriesPosition(slot, part))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.seriesPosition");
    }

    @Test
    void shouldOrderExtrasAroundTheParts() {
        long beforeFirst = new SeriesPosition(SeriesSlot.EXTRA_BEFORE_FIRST).orderKey();
        long partOne = new SeriesPosition(SeriesSlot.PART, 1).orderKey();
        long afterOne = new SeriesPosition(SeriesSlot.EXTRA_AFTER_PART, 1).orderKey();
        long partTwo = new SeriesPosition(SeriesSlot.PART, 2).orderKey();
        long atEnd = new SeriesPosition(SeriesSlot.EXTRA_AT_END).orderKey();
        long unnumbered = new SeriesPosition(SeriesSlot.UNNUMBERED).orderKey();

        assertThat(List.of(beforeFirst, partOne, afterOne, partTwo, atEnd, unnumbered))
                .isSorted()
                .doesNotHaveDuplicates();
    }

    @Test
    void shouldRenumberOnlyNumberedSlots() {
        Map<Integer, Integer> swapped = Map.of(1, 2, 2, 1);

        assertThat(new SeriesPosition(SeriesSlot.PART, 1).renumbered(swapped))
                .isEqualTo(new SeriesPosition(SeriesSlot.PART, 2));
        assertThat(new SeriesPosition(SeriesSlot.EXTRA_AFTER_PART, 2).renumbered(swapped))
                .isEqualTo(new SeriesPosition(SeriesSlot.EXTRA_AFTER_PART, 1));
        assertThat(new SeriesPosition(SeriesSlot.PART, 3).renumbered(swapped))
                .isEqualTo(new SeriesPosition(SeriesSlot.PART, 3));
        assertThat(new SeriesPosition(SeriesSlot.EXTRA_AT_END).renumbered(swapped))
                .isEqualTo(new SeriesPosition(SeriesSlot.EXTRA_AT_END));
    }

    private static Stream<Arguments> invalidOrders() {
        return Stream.of(
                Arguments.of(SeriesSlot.PART, 1, 1),
                Arguments.of(SeriesSlot.EXTRA_AT_END, null, 1),
                Arguments.of(SeriesSlot.UNNUMBERED, null, 0),
                Arguments.of(SeriesSlot.UNNUMBERED, null, 10000));
    }

    @ParameterizedTest
    @MethodSource("invalidOrders")
    void shouldKeepAnOrderOnlyForUnnumberedBooks(SeriesSlot slot, Integer part, Integer order) {
        assertThatThrownBy(() -> new SeriesPosition(slot, part, order))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.seriesPosition");
    }

    @Test
    void shouldOrderUnnumberedBooksByTheirOrderAfterTheExtrasAtTheEnd() {
        long atEnd = new SeriesPosition(SeriesSlot.EXTRA_AT_END).orderKey();
        long first = new SeriesPosition(SeriesSlot.UNNUMBERED, null, 1).orderKey();
        long second = new SeriesPosition(SeriesSlot.UNNUMBERED, null, 2).orderKey();
        long last = new SeriesPosition(SeriesSlot.UNNUMBERED, null, SeriesPosition.MAX_ORDER).orderKey();
        long withoutOrder = new SeriesPosition(SeriesSlot.UNNUMBERED).orderKey();

        assertThat(List.of(atEnd, first, second, last, withoutOrder)).isSorted().doesNotHaveDuplicates();
    }

    @Test
    void shouldGiveAnOrderOnlyToUnnumberedBooks() {
        assertThat(new SeriesPosition(SeriesSlot.UNNUMBERED).inOrder(3))
                .isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED, null, 3));
        assertThat(new SeriesPosition(SeriesSlot.PART, 1).inOrder(3)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 1));
    }

    @Test
    void shouldKeepThePreviousOrderWhenTheBookStaysUnnumbered() {
        SeriesPosition previous = new SeriesPosition(SeriesSlot.UNNUMBERED, null, 4);

        assertThat(new SeriesPosition(SeriesSlot.UNNUMBERED).keepingOrderOf(previous))
                .isEqualTo(previous);
        assertThat(new SeriesPosition(SeriesSlot.PART, 2).keepingOrderOf(previous))
                .isEqualTo(new SeriesPosition(SeriesSlot.PART, 2));
        assertThat(new SeriesPosition(SeriesSlot.UNNUMBERED, null, 1).keepingOrderOf(previous))
                .isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED, null, 1));
    }
}
