package com.sladamos.organizer.domain.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotePageTreeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 19);

    private final NotePage flat = page("Mieszkanie", Optional.empty(), 0);
    private final NotePage viewing = page("Oględziny", Optional.of(flat.id()), 0);
    private final NotePage photos = page("Zdjęcia", Optional.of(viewing.id()), 0);
    private final NotePage loan = page("Rata", Optional.of(flat.id()), 1);
    private final NotePage study = page("Nauka", Optional.empty(), 1);

    private NotePage page(String title, Optional<NotePageId> parentId, long position) {
        NotePageId id = new NotePageId(UUID.randomUUID());
        return new NotePage(id, new NotePageTitle(title), new NotePagePlace(parentId, position));
    }

    @Test
    void hidesEverythingUnderAPageInTheTrash() {
        NotePageTree tree = new NotePageTree(List.of(flat.trashed(TODAY), viewing, photos, loan, study));

        assertThat(tree.active()).containsExactly(study);
        assertThat(tree.subpagesInTrashWith(flat.id())).isEqualTo(3);
        assertThatThrownBy(() -> tree.requireActive(photos.id())).hasMessageContaining("organizer.page.inTrash");
    }

    @Test
    void doesNotCountPagesTrashedEarlierOnTheirOwn() {
        NotePageTree tree = new NotePageTree(List.of(flat.trashed(TODAY), viewing.trashed(TODAY), photos, loan));

        assertThat(tree.subpagesInTrashWith(flat.id())).isEqualTo(1);
        assertThat(tree.subpagesInTrashWith(viewing.id())).isEqualTo(1);
    }

    @Test
    void putsAPageBeforeTheChosenOne() {
        NotePageTree tree = new NotePageTree(List.of(flat, viewing, photos, loan, study));

        List<NotePage> moved =
                tree.moved(study.id(), new NotePageTarget(Optional.of(flat.id()), Optional.of(loan.id())));

        assertThat(moved).extracting(NotePage::id).containsExactly(viewing.id(), study.id(), loan.id());
        assertThat(moved).extracting(page -> page.place().position()).containsExactly(0L, 1L, 2L);
        assertThat(moved.get(1).place().parentId()).contains(flat.id());
    }

    @Test
    void putsAPageAtTheEndWithoutAChosenOne() {
        NotePageTree tree = new NotePageTree(List.of(flat, viewing, photos, loan, study));

        List<NotePage> moved = tree.moved(viewing.id(), new NotePageTarget(Optional.empty(), Optional.empty()));

        assertThat(moved).extracting(NotePage::id).containsExactly(flat.id(), study.id(), viewing.id());
    }

    @Test
    void refusesToPutAPageInsideItself() {
        NotePageTree tree = new NotePageTree(List.of(flat, viewing, photos, loan, study));

        for (NotePage target : List.of(flat, viewing, photos)) {
            assertThatThrownBy(
                            () -> tree.moved(flat.id(), new NotePageTarget(Optional.of(target.id()), Optional.empty())))
                    .hasMessageContaining("organizer.page.insideItself");
        }
    }

    @Test
    void listsParentsBeforeTheirSubpages() {
        NotePageTree tree = new NotePageTree(List.of(photos, loan, viewing, flat));

        assertThat(tree.fromTheTop()).containsSubsequence(flat, viewing, photos).contains(loan);
    }

    @Test
    void refusesACircleAndAnUnknownParent() {
        NotePage first = page("A", Optional.of(viewing.id()), 0);
        NotePage circle = new NotePage(viewing.id(), viewing.title(), new NotePagePlace(Optional.of(first.id()), 0));

        assertThatThrownBy(() -> new NotePageTree(List.of(first, circle)))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new NotePageTree(List.of(viewing))).isInstanceOf(InvalidOrganizerValueException.class);
    }
}
