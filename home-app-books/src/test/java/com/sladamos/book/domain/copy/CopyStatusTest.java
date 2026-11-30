package com.sladamos.book.domain.copy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.stream.Stream;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CopyStatusTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final Person jan = new Person("Jan");
    private final CopyDate copySince = new CopyDate(
            LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    Stream<Arguments> copies() {
        return Stream.of(
                Arguments.of(CopyStatus.ON_SHELF, new Copy.OnShelf()),
                Arguments.of(CopyStatus.LENT_TO, new Copy.LentTo(jan, november25)),
                Arguments.of(CopyStatus.BORROWED_FROM, new Copy.BorrowedFrom(jan, november25)),
                Arguments.of(CopyStatus.RETURNED_TO_OWNER, new Copy.ReturnedToOwner(jan, copySince)),
                Arguments.of(CopyStatus.WISHLIST, new Copy.Wishlist()));
    }

    @ParameterizedTest
    @MethodSource("copies")
    void shouldRestoreCopyFromItsStoredParts(CopyStatus status, Copy expected) {
        Copy restored =
                status.restore(expected.person().orElse(null), expected.since().orElse(null));

        assertThat(restored).isEqualTo(expected);
        assertThat(restored.status()).isEqualTo(status);
    }
}
