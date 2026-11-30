package com.sladamos.book.domain.copy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class CopyStateTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final Person jan = new Person("Jan");
    private final Person ola = new Person("Ola");
    private final CopyDate copySince = new CopyDate(
            LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void shouldLendCopyFromShelf() {
        CopyState lent = new CopyOnShelf().lendTo(jan, november25);

        assertThat(lent.status()).isEqualTo(CopyStatus.LENT_TO);
        assertThat(lent.person()).contains(jan);
        assertThat(lent.since()).contains(november25);
    }

    @Test
    void shouldPutLentCopyBackOnShelfWhenReturned() {
        CopyState returned = new CopyLentTo(jan, november25).returnFromBorrower();

        assertThat(returned.status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(returned.person()).isEmpty();
        assertThat(returned.since()).isEmpty();
    }

    @Test
    void shouldRequireDateOfEveryLoanAndReturn() {
        assertThatThrownBy(() -> new CopyLentTo(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
        assertThatThrownBy(() -> new CopyBorrowedFrom(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
        assertThatThrownBy(() -> new CopyReturnedToOwner(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
    }

    @Test
    void shouldKeepWishedCopyWithoutPerson() {
        CopyState wished = new CopyOnWishlist();

        assertThat(wished.status()).isEqualTo(CopyStatus.WISHLIST);
        assertThat(wished.person()).isEmpty();
        assertThat(wished.since()).isEmpty();
    }

    @Test
    void shouldBorrowCopyFromWishlist() {
        CopyState borrowed = new CopyOnWishlist().borrowFrom(jan, november25);

        assertThat(borrowed.status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(borrowed.person()).contains(jan);
    }

    @Test
    void shouldRememberOwnerAndDateWhenBorrowedCopyIsGivenBack() {
        CopyState givenBack = new CopyBorrowedFrom(jan, november25).giveBackToOwner(copySince);

        assertThat(givenBack.status()).isEqualTo(CopyStatus.RETURNED_TO_OWNER);
        assertThat(givenBack.person()).contains(jan);
        assertThat(givenBack.since()).contains(copySince);
    }

    @Test
    void shouldBorrowGivenBackCopyAgain() {
        CopyState borrowedAgain = new CopyReturnedToOwner(jan, copySince).borrowFrom(ola, november25);

        assertThat(borrowedAgain.status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(borrowedAgain.person()).contains(ola);
        assertThat(borrowedAgain.since()).contains(november25);
    }

    @Test
    void shouldPutCopyOnShelfWhenAcquiredWithoutOwningIt() {
        assertThat(new CopyOnWishlist().acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(new CopyBorrowedFrom(jan, november25).acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(new CopyReturnedToOwner(jan, copySince).acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
    }

    @Test
    void shouldNotLendCopyThatIsNotOnShelf() {
        assertThatThrownBy(() -> new CopyLentTo(jan, november25).lendTo(jan, november25))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.lend.notOnShelf");
        assertThatThrownBy(() -> new CopyOnWishlist().lendTo(jan, november25))
                .isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> new CopyBorrowedFrom(jan, november25).lendTo(jan, november25))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldNotReturnCopyThatIsNotLent() {
        assertThatThrownBy(() -> new CopyOnShelf().returnFromBorrower())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.return.notLent");
    }

    @Test
    void shouldNotBorrowCopyThatIsAlreadyHeld() {
        assertThatThrownBy(() -> new CopyOnShelf().borrowFrom(jan, november25))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.borrow.alreadyHeld");
        assertThatThrownBy(() -> new CopyLentTo(jan, november25).borrowFrom(ola, november25))
                .isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> new CopyBorrowedFrom(jan, november25).borrowFrom(ola, november25))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldGiveBackOnlyBorrowedCopy() {
        assertThatThrownBy(() -> new CopyOnShelf().giveBackToOwner(copySince))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.giveBack.notBorrowed");
        assertThatThrownBy(() -> new CopyReturnedToOwner(jan, copySince).giveBackToOwner(copySince))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldNotAcquireOwnedCopy() {
        assertThatThrownBy(() -> new CopyOnShelf().acquire())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.acquire.alreadyOwned");
        assertThatThrownBy(() -> new CopyLentTo(jan, november25).acquire())
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldRequirePersonForLentAndBorrowedCopies() {
        assertThatThrownBy(() -> new CopyLentTo(null, november25)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new CopyBorrowedFrom(null, november25)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new CopyReturnedToOwner(null, copySince)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldRequireDateForCopyGivenBackToOwner() {
        assertThatThrownBy(() -> new CopyReturnedToOwner(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
    }

    @Test
    void shouldExposeTranslationKeyOfRejectedTransition() {
        assertThatThrownBy(() -> new CopyOnShelf().acquire())
                .isInstanceOfSatisfying(
                        BookRuleViolationException.class,
                        exception -> assertThat(exception.messageKey()).isEqualTo("book.copy.acquire.alreadyOwned"));
    }

    @Test
    void shouldCompareCopiesByStatusPersonAndDate() {
        assertThat(new CopyLentTo(jan, november25))
                .isEqualTo(new CopyLentTo(jan, november25))
                .hasSameHashCodeAs(new CopyLentTo(jan, november25))
                .isNotEqualTo(new CopyLentTo(ola, november25))
                .isNotEqualTo(new CopyLentTo(jan, copySince))
                .isNotEqualTo(new CopyBorrowedFrom(jan, november25))
                .isNotEqualTo("LENT_TO");
        assertThat(new CopyOnShelf()).isEqualTo(new CopyOnShelf()).isNotEqualTo(new CopyOnWishlist());
    }

    @Test
    void shouldRejectEveryTransitionTheStateDoesNotAllow() {
        CopyState onShelf = new CopyOnShelf();
        CopyState lent = new CopyLentTo(jan, november25);
        CopyState borrowed = new CopyBorrowedFrom(jan, november25);
        CopyState givenBack = new CopyReturnedToOwner(jan, november25);
        CopyState wished = new CopyOnWishlist();

        assertRejected(onShelf::returnFromBorrower, "book.copy.return.notLent");
        assertRejected(() -> onShelf.borrowFrom(ola, november25), "book.copy.borrow.alreadyHeld");
        assertRejected(() -> onShelf.giveBackToOwner(november25), "book.copy.giveBack.notBorrowed");
        assertRejected(onShelf::acquire, "book.copy.acquire.alreadyOwned");
        assertRejected(() -> lent.lendTo(ola, november25), "book.copy.lend.notOnShelf");
        assertRejected(() -> lent.borrowFrom(ola, november25), "book.copy.borrow.alreadyHeld");
        assertRejected(() -> lent.giveBackToOwner(november25), "book.copy.giveBack.notBorrowed");
        assertRejected(lent::acquire, "book.copy.acquire.alreadyOwned");
        assertRejected(() -> borrowed.lendTo(ola, november25), "book.copy.lend.notOnShelf");
        assertRejected(borrowed::returnFromBorrower, "book.copy.return.notLent");
        assertRejected(() -> borrowed.borrowFrom(ola, november25), "book.copy.borrow.alreadyHeld");
        assertRejected(() -> givenBack.lendTo(ola, november25), "book.copy.lend.notOnShelf");
        assertRejected(givenBack::returnFromBorrower, "book.copy.return.notLent");
        assertRejected(() -> givenBack.giveBackToOwner(november25), "book.copy.giveBack.notBorrowed");
        assertRejected(() -> wished.lendTo(ola, november25), "book.copy.lend.notOnShelf");
        assertRejected(wished::returnFromBorrower, "book.copy.return.notLent");
        assertRejected(() -> wished.giveBackToOwner(november25), "book.copy.giveBack.notBorrowed");
    }

    private void assertRejected(ThrowingCallable transition, String messageKey) {
        assertThatThrownBy(transition).isInstanceOfSatisfying(BookRuleViolationException.class, exception -> assertThat(
                        exception.messageKey())
                .isEqualTo(messageKey));
    }

    @Test
    void shouldCompareBorrowedAndGivenBackCopiesByOwnerAndDate() {
        assertThat(new CopyBorrowedFrom(jan, november25))
                .isEqualTo(new CopyBorrowedFrom(jan, november25))
                .hasSameHashCodeAs(new CopyBorrowedFrom(jan, november25))
                .isNotEqualTo(new CopyBorrowedFrom(ola, november25))
                .isNotEqualTo(new CopyBorrowedFrom(jan, copySince))
                .isNotEqualTo(new CopyReturnedToOwner(jan, november25));
        assertThat(new CopyReturnedToOwner(jan, november25))
                .isEqualTo(new CopyReturnedToOwner(jan, november25))
                .hasSameHashCodeAs(new CopyReturnedToOwner(jan, november25))
                .isNotEqualTo(new CopyReturnedToOwner(ola, november25))
                .isNotEqualTo(new CopyReturnedToOwner(jan, copySince))
                .isNotEqualTo(new CopyBorrowedFrom(jan, november25));
    }
}
