package com.sladamos.organizer.domain.checklist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ChecklistItemsTest {

    private final ChecklistItem milk = item("Mleko", 0);
    private final ChecklistItem bread = item("Chleb", 1);
    private final ChecklistItems items = new ChecklistItems(List.of(milk, bread));

    private static ChecklistItem item(String text, long position) {
        return new ChecklistItem(newId(), new ChecklistItemText(text), new ChecklistItemState(position, false));
    }

    private static ChecklistItemId newId() {
        return new ChecklistItemId(UUID.randomUUID());
    }

    private static ChecklistItemChange added(String text) {
        return new ChecklistItemChange(newId(), Optional.of(new ChecklistItemText(text)), Optional.empty(), NOWHERE);
    }

    private static final Optional<Long> NOWHERE = Optional.empty();

    private static ChecklistItemChange ticked(ChecklistItemId id, boolean checked) {
        return new ChecklistItemChange(id, Optional.empty(), Optional.of(checked), NOWHERE);
    }

    private static ChecklistChanges changes(ChecklistItemChange... changes) {
        return new ChecklistChanges(List.of(changes), Set.of());
    }

    private static List<String> texts(ChecklistItems items) {
        return items.items().stream().map(item -> item.text().value()).toList();
    }

    @Test
    void addsItemsAtTheEndInTheirOrder() {
        ChecklistItems changed = items.changed(changes(added("Jajka"), added("Masło")));

        assertThat(texts(changed)).containsExactly("Mleko", "Chleb", "Jajka", "Masło");
    }

    @Test
    void ticksAnItemWithoutMovingIt() {
        ChecklistItems changed = items.changed(changes(ticked(milk.id(), true)));

        assertThat(texts(changed)).containsExactly("Mleko", "Chleb");
        assertThat(changed.items()).extracting(item -> item.state().checked()).containsExactly(true, false);
    }

    @Test
    void movesAnItemToAnotherPosition() {
        ChecklistItemChange moved =
                new ChecklistItemChange(bread.id(), Optional.empty(), Optional.empty(), Optional.of(-1L));

        assertThat(texts(items.changed(changes(moved)))).containsExactly("Chleb", "Mleko");
    }

    @Test
    void removesAnItemAndDoesNotMindAnUnknownOne() {
        ChecklistChanges removal = new ChecklistChanges(List.of(), Set.of(milk.id(), newId()));

        assertThat(texts(items.changed(removal))).containsExactly("Chleb");
    }

    @Test
    void ignoresATickOfAnItemRemovedInTheMeantime() {
        assertThat(items.changed(changes(ticked(newId(), true)))).isEqualTo(items);
    }

    @Test
    void copiesTextsAsNewItemsThatAreNotTicked() {
        ChecklistItems copy = items.changed(changes(ticked(milk.id(), true))).copy();

        assertThat(texts(copy)).containsExactly("Mleko", "Chleb");
        assertThat(copy.items()).noneMatch(item -> item.state().checked());
        assertThat(copy.items()).extracting(ChecklistItem::id).doesNotContain(milk.id(), bread.id());
    }

    @Test
    void holdsTwoHundredItemsAndNotOneMore() {
        ChecklistItemChange[] many = IntStream.range(0, 198)
                .mapToObj(number -> added("Pozycja " + number))
                .toArray(ChecklistItemChange[]::new);
        ChecklistItems full = items.changed(changes(many));

        assertThat(full.items()).hasSize(200);
        assertThatThrownBy(() -> full.changed(changes(added("Za dużo"))))
                .isInstanceOf(InvalidOrganizerValueException.class);
    }
}
