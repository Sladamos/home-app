package com.sladamos.book.application.series;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.catalog.PutOutcome;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesNotFoundException;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SeriesServiceTest {

    private final InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();
    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final SeriesService seriesService = new SeriesService(seriesRepository, bookRepository);
    private final SeriesId witcher = new SeriesId(UUID.randomUUID());
    private final Set<Genre> fantasy = Set.of(new Genre("Fantasy"));

    @BeforeEach
    void addWitcher() {
        seriesService.put(new PutSeriesCommand(witcher, new SeriesName("Wiedźmin"), fantasy));
    }

    private Book bookIn(String title, SeriesPosition position, Volume volume) {
        Book book = new Book(
                bookRepository.nextId(),
                new InitialBookState(new Title(title), new Authors(Set.of(new AuthorName("Andrzej Sapkowski")))));
        book.changeGenres(Set.of(new Genre("Fantasy"), new Genre("Klasyka")));
        book.placeInSeries(new SeriesPlacement(witcher, position));
        book.changeEdition(new Edition(null, null, null, null, null, null, false, volume));
        bookRepository.save(book);
        return book;
    }

    private Book part(String title, int part) {
        return bookIn(title, new SeriesPosition(SeriesSlot.PART, part), null);
    }

    private SeriesOrder partsOnly(List<List<BookId>> parts) {
        return new SeriesOrder(parts, null);
    }

    private Book unnumbered(String title) {
        return bookIn(title, new SeriesPosition(SeriesSlot.UNNUMBERED), null);
    }

    private SeriesPosition positionOf(Book book) {
        return book.series().orElseThrow().position();
    }

    @Test
    void shouldCreateSeriesOnceAndReplaceItOnRepeatedPut() {
        PutOutcome repeated =
                seriesService.put(new PutSeriesCommand(witcher, new SeriesName("Saga o wiedźminie"), Set.of()));

        assertThat(repeated).isEqualTo(PutOutcome.ALREADY_EXISTED);
        assertThat(seriesRepository.get(witcher).name()).isEqualTo(new SeriesName("Saga o wiedźminie"));
        assertThat(seriesRepository.get(witcher).mainGenres()).isEmpty();
    }

    @Test
    void shouldRejectSecondSeriesWithTheSameName() {
        SeriesId other = new SeriesId(UUID.randomUUID());

        assertThatThrownBy(() -> seriesService.put(new PutSeriesCommand(other, new SeriesName(" wiedźmin "), fantasy)))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.series.nameTaken");
    }

    @Test
    void shouldSwapOldMainGenresForNewOnesInEveryBookOfTheSeries() {
        Book lastWish = part("Ostatnie życzenie", 1);
        Set<Genre> darkFantasy = Set.of(new Genre("Dark fantasy"));

        seriesService.patch(new PatchSeriesCommand(witcher, null, darkFantasy, null));

        assertThat(lastWish.genres()).containsExactlyInAnyOrder(new Genre("Dark fantasy"), new Genre("Klasyka"));
        assertThat(seriesRepository.get(witcher).name()).isEqualTo(new SeriesName("Wiedźmin"));
    }

    @Test
    void shouldLeaveBooksAloneWhenOnlyRenaming() {
        Book lastWish = part("Ostatnie życzenie", 1);

        seriesService.patch(new PatchSeriesCommand(witcher, new SeriesName("Saga o wiedźminie"), null, null));

        assertThat(seriesRepository.get(witcher).name()).isEqualTo(new SeriesName("Saga o wiedźminie"));
        assertThat(lastWish.genres()).containsExactlyInAnyOrder(new Genre("Fantasy"), new Genre("Klasyka"));
    }

    @Test
    void shouldReportMissingSeries() {
        SeriesId missing = new SeriesId(UUID.randomUUID());

        assertThatThrownBy(() -> seriesService.patch(new PatchSeriesCommand(missing, null, null, null)))
                .isInstanceOf(SeriesNotFoundException.class);
    }

    @Test
    void shouldRenumberPartsMovingVolumesAndExtrasAlong() {
        Book lastWish = part("Ostatnie życzenie", 1);
        Book bloodOne = bookIn("Krew elfów I", new SeriesPosition(SeriesSlot.PART, 2), new Volume(1, 2));
        Book bloodTwo = bookIn("Krew elfów II", new SeriesPosition(SeriesSlot.PART, 2), new Volume(2, 2));
        Book between = bookIn("Coś się kończy", new SeriesPosition(SeriesSlot.EXTRA_AFTER_PART, 1), null);
        Book atEnd = bookIn("Rozdroże kruków", new SeriesPosition(SeriesSlot.EXTRA_AT_END), null);
        List<List<BookId>> order = List.of(List.of(bloodTwo.id(), bloodOne.id()), List.of(lastWish.id()));

        seriesService.patch(new PatchSeriesCommand(witcher, null, null, partsOnly(order)));
        seriesService.patch(new PatchSeriesCommand(witcher, null, null, partsOnly(order)));

        assertThat(positionOf(bloodOne)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 1));
        assertThat(positionOf(bloodTwo)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 1));
        assertThat(bloodTwo.edition().volume()).isEqualTo(new Volume(2, 2));
        assertThat(positionOf(lastWish)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 2));
        assertThat(positionOf(between)).isEqualTo(new SeriesPosition(SeriesSlot.EXTRA_AFTER_PART, 2));
        assertThat(positionOf(atEnd)).isEqualTo(new SeriesPosition(SeriesSlot.EXTRA_AT_END));
    }

    @Test
    void shouldRejectOrderThatSplitsOrMissesParts() {
        Book lastWish = part("Ostatnie życzenie", 1);
        Book bloodOne = bookIn("Krew elfów I", new SeriesPosition(SeriesSlot.PART, 2), new Volume(1, 2));
        Book bloodTwo = bookIn("Krew elfów II", new SeriesPosition(SeriesSlot.PART, 2), new Volume(2, 2));
        List<List<BookId>> missing = List.of(List.of(lastWish.id()), List.of(bloodOne.id()));
        List<List<BookId>> split = List.of(List.of(bloodOne.id()), List.of(lastWish.id()), List.of(bloodTwo.id()));
        List<List<BookId>> mixed = List.of(List.of(lastWish.id(), bloodOne.id(), bloodTwo.id()));
        List<List<BookId>> repeated =
                List.of(List.of(lastWish.id(), lastWish.id()), List.of(bloodOne.id(), bloodTwo.id()));

        for (List<List<BookId>> order : List.of(missing, split, mixed, repeated)) {
            assertThatThrownBy(() -> seriesService.patch(new PatchSeriesCommand(witcher, null, null, partsOnly(order))))
                    .isInstanceOf(BookRuleViolationException.class)
                    .hasMessage("book.series.order");
        }
        assertThat(positionOf(lastWish)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 1));
    }

    @Test
    void shouldIgnoreTrashedBooksWhenReordering() {
        Book lastWish = part("Ostatnie życzenie", 1);
        Book trashed = part("Miecz przeznaczenia", 2);
        trashed.moveToTrash(Instant.parse("2026-11-30T12:00:00Z"));

        seriesService.patch(new PatchSeriesCommand(witcher, null, null, partsOnly(List.of(List.of(lastWish.id())))));

        assertThat(positionOf(lastWish)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 1));
        assertThat(positionOf(trashed)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 2));
    }

    @Test
    void shouldKeepUnnumberedBooksInTheGivenOrderWithoutNumbers() {
        Book first = part("Ostatnie życzenie", 1);
        Book wolfheart = unnumbered("Serce wilka");
        Book arthas = unnumbered("Arthas");
        Book illidan = unnumbered("Illidan");
        SeriesOrder order = new SeriesOrder(null, List.of(illidan.id(), wolfheart.id(), arthas.id()));

        seriesService.patch(new PatchSeriesCommand(witcher, null, null, order));
        seriesService.patch(new PatchSeriesCommand(witcher, null, null, order));

        assertThat(positionOf(illidan)).isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED, null, 1));
        assertThat(positionOf(wolfheart)).isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED, null, 2));
        assertThat(positionOf(arthas)).isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED, null, 3));
        assertThat(positionOf(first)).isEqualTo(new SeriesPosition(SeriesSlot.PART, 1));
    }

    @Test
    void shouldRejectUnnumberedOrderThatMissesRepeatsOrNumbersBooks() {
        Book first = part("Ostatnie życzenie", 1);
        Book arthas = unnumbered("Arthas");
        Book illidan = unnumbered("Illidan");
        List<BookId> missing = List.of(arthas.id());
        List<BookId> repeated = List.of(arthas.id(), arthas.id(), illidan.id());
        List<BookId> numbered = List.of(arthas.id(), illidan.id(), first.id());

        for (List<BookId> unnumbered : List.of(missing, repeated, numbered)) {
            SeriesOrder order = new SeriesOrder(null, unnumbered);
            assertThatThrownBy(() -> seriesService.patch(new PatchSeriesCommand(witcher, null, null, order)))
                    .isInstanceOf(BookRuleViolationException.class)
                    .hasMessage("book.series.order");
        }
        assertThat(positionOf(arthas)).isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED));
    }

    @Test
    void shouldSaveOnlyTheBooksWhosePlaceChanged() {
        Book first = part("Ostatnie życzenie", 1);
        Book second = part("Miecz przeznaczenia", 2);
        Book third = part("Krew elfów", 3);
        Book arthas = unnumbered("Arthas");
        Book illidan = unnumbered("Illidan");
        Book wolfheart = unnumbered("Serce wilka");
        List<List<BookId>> parts = List.of(List.of(second.id()), List.of(first.id()), List.of(third.id()));
        List<BookId> unnumberedBooks = List.of(arthas.id(), wolfheart.id(), illidan.id());
        seriesService.patch(new PatchSeriesCommand(witcher, null, null, new SeriesOrder(null, unnumberedBooks)));
        bookRepository.forgetSaves();
        List<BookId> swapped = List.of(arthas.id(), illidan.id(), wolfheart.id());

        seriesService.patch(new PatchSeriesCommand(witcher, null, null, new SeriesOrder(parts, swapped)));

        assertThat(bookRepository.savedBooks())
                .containsExactlyInAnyOrder(first.id(), second.id(), illidan.id(), wolfheart.id());
        bookRepository.forgetSaves();
        seriesService.patch(new PatchSeriesCommand(witcher, null, null, new SeriesOrder(parts, swapped)));
        assertThat(bookRepository.savedBooks()).isEmpty();
    }
}
