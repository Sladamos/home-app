package com.sladamos.finance.domain.kind;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class HighlightedKindsTest {

    private Set<ExpenseKindId> kinds(int count) {
        return IntStream.range(0, count)
                .mapToObj(index -> new ExpenseKindId(UUID.randomUUID()))
                .collect(Collectors.toSet());
    }

    @Test
    void forgetsKindsWhenTheBiggestAreShown() {
        assertThat(new HighlightedKinds(HighlightMode.BIGGEST, kinds(2)).kindIds())
                .isEmpty();
    }

    @Test
    void acceptsUpToThreeChosenKindsAndAnyNumberOfSkippedOnes() {
        assertThat(new HighlightedKinds(HighlightMode.CHOSEN, kinds(3)).kindIds())
                .hasSize(3);
        assertThat(new HighlightedKinds(HighlightMode.EXCEPT, kinds(7)).kindIds())
                .hasSize(7);
    }

    @Test
    void refusesFourChosenKindsAndAnEmptyChoice() {
        assertThatThrownBy(() -> new HighlightedKinds(HighlightMode.CHOSEN, kinds(4)))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.highlightedKinds");
        assertThatThrownBy(() -> new HighlightedKinds(HighlightMode.CHOSEN, kinds(0)))
                .isInstanceOf(InvalidFinanceValueException.class);
        assertThatThrownBy(() -> new HighlightedKinds(HighlightMode.EXCEPT, null))
                .isInstanceOf(InvalidFinanceValueException.class);
        assertThatThrownBy(() -> new HighlightedKinds(null, kinds(1))).isInstanceOf(InvalidFinanceValueException.class);
    }

    @Test
    void goesBackToTheBiggestWhenTheLastPickedKindIsRemoved() {
        ExpenseKindId gone = new ExpenseKindId(UUID.randomUUID());
        HighlightedKinds highlighted = new HighlightedKinds(HighlightMode.CHOSEN, Set.of(gone));

        assertThat(highlighted.without(gone).mode()).isEqualTo(HighlightMode.BIGGEST);
    }

    @Test
    void keepsTheOtherPickedKindsWhenOneIsRemoved() {
        ExpenseKindId gone = new ExpenseKindId(UUID.randomUUID());
        ExpenseKindId kept = new ExpenseKindId(UUID.randomUUID());
        HighlightedKinds highlighted = new HighlightedKinds(HighlightMode.EXCEPT, Set.of(gone, kept));

        assertThat(highlighted.without(gone)).isEqualTo(new HighlightedKinds(HighlightMode.EXCEPT, Set.of(kept)));
    }
}
