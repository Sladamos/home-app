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

class CopyTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final Person jan = new Person("Jan");
    private final Person ola = new Person("Ola");
    private final CopyDate copySince = new CopyDate(
            LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void shouldLendCopyFromShelf() {
        Copy lent = new Copy.OnShelf().lendTo(jan, november25);

        assertThat(lent.status()).isEqualTo(CopyStatus.LENT_TO);
        assertThat(lent.person()).contains(jan);
        assertThat(lent.since()).contains(november25);
    }

    @Test
    void shouldPutLentCopyBackOnShelfWhenReturned() {
        Copy returned = new Copy.LentTo(jan, november25).returnFromBorrower();

        assertThat(returned.status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(returned.person()).isEmpty();
        assertThat(returned.since()).isEmpty();
    }

    @Test
    void shouldRequireDateOfEveryLoanAndReturn() {
        assertThatThrownBy(() -> new Copy.LentTo(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
        assertThatThrownBy(() -> new Copy.BorrowedFrom(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
        assertThatThrownBy(() -> new Copy.ReturnedToOwner(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
    }

    @Test
    void shouldKeepWishedCopyWithoutPerson() {
        Copy wished = new Copy.Wishlist();

        assertThat(wished.status()).isEqualTo(CopyStatus.WISHLIST);
        assertThat(wished.person()).isEmpty();
        assertThat(wished.since()).isEmpty();
    }

    @Test
    void shouldBorrowCopyFromWishlist() {
        Copy borrowed = new Copy.Wishlist().borrowFrom(jan, november25);

        assertThat(borrowed.status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(borrowed.person()).contains(jan);
    }

    @Test
    void shouldRememberOwnerAndDateWhenBorrowedCopyIsGivenBack() {
        Copy givenBack = new Copy.BorrowedFrom(jan, november25).giveBackToOwner(copySince);

        assertThat(givenBack.status()).isEqualTo(CopyStatus.RETURNED_TO_OWNER);
        assertThat(givenBack.person()).contains(jan);
        assertThat(givenBack.since()).contains(copySince);
    }

    @Test
    void shouldBorrowGivenBackCopyAgain() {
        Copy borrowedAgain = new Copy.ReturnedToOwner(jan, copySince).borrowFrom(ola, november25);

        assertThat(borrowedAgain.status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(borrowedAgain.person()).contains(ola);
        assertThat(borrowedAgain.since()).contains(november25);
    }

    @Test
    void shouldPutCopyOnShelfWhenAcquiredWithoutOwningIt() {
        assertThat(new Copy.Wishlist().acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(new Copy.BorrowedFrom(jan, november25).acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(new Copy.ReturnedToOwner(jan, copySince).acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
    }

    @Test
    void shouldNotLendCopyThatIsNotOnShelf() {
        assertThatThrownBy(() -> new Copy.LentTo(jan, november25).lendTo(jan, november25))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.lend.notOnShelf");
        assertThatThrownBy(() -> new Copy.Wishlist().lendTo(jan, november25))
                .isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> new Copy.BorrowedFrom(jan, november25).lendTo(jan, november25))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldNotReturnCopyThatIsNotLent() {
        assertThatThrownBy(() -> new Copy.OnShelf().returnFromBorrower())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.return.notLent");
    }

    @Test
    void shouldNotBorrowCopyThatIsAlreadyHeld() {
        assertThatThrownBy(() -> new Copy.OnShelf().borrowFrom(jan, november25))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.borrow.alreadyHeld");
        assertThatThrownBy(() -> new Copy.LentTo(jan, november25).borrowFrom(ola, november25))
                .isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> new Copy.BorrowedFrom(jan, november25).borrowFrom(ola, november25))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldGiveBackOnlyBorrowedCopy() {
        assertThatThrownBy(() -> new Copy.OnShelf().giveBackToOwner(copySince))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.giveBack.notBorrowed");
        assertThatThrownBy(() -> new Copy.ReturnedToOwner(jan, copySince).giveBackToOwner(copySince))
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldNotAcquireOwnedCopy() {
        assertThatThrownBy(() -> new Copy.OnShelf().acquire())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.acquire.alreadyOwned");
        assertThatThrownBy(() -> new Copy.LentTo(jan, november25).acquire())
                .isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldRequirePersonForLentAndBorrowedCopies() {
        assertThatThrownBy(() -> new Copy.LentTo(null, november25)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new Copy.BorrowedFrom(null, november25)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new Copy.ReturnedToOwner(null, copySince)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldRequireDateForCopyGivenBackToOwner() {
        assertThatThrownBy(() -> new Copy.ReturnedToOwner(jan, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copyDate");
    }

    @Test
    void shouldExposeTranslationKeyOfRejectedTransition() {
        assertThatThrownBy(() -> new Copy.OnShelf().acquire())
                .isInstanceOfSatisfying(
                        BookRuleViolationException.class,
                        exception -> assertThat(exception.messageKey()).isEqualTo("book.copy.acquire.alreadyOwned"));
    }

    @Test
    void shouldCompareCopiesByStatusPersonAndDate() {
        assertThat(new Copy.LentTo(jan, november25))
                .isEqualTo(new Copy.LentTo(jan, november25))
                .hasSameHashCodeAs(new Copy.LentTo(jan, november25))
                .isNotEqualTo(new Copy.LentTo(ola, november25))
                .isNotEqualTo(new Copy.LentTo(jan, copySince))
                .isNotEqualTo(new Copy.BorrowedFrom(jan, november25))
                .isNotEqualTo("LENT_TO");
        assertThat(new Copy.OnShelf()).isEqualTo(new Copy.OnShelf()).isNotEqualTo(new Copy.Wishlist());
    }

    @Test
    void shouldRejectEveryTransitionTheStateDoesNotAllow() {
        Copy onShelf = new Copy.OnShelf();
        Copy lent = new Copy.LentTo(jan, november25);
        Copy borrowed = new Copy.BorrowedFrom(jan, november25);
        Copy givenBack = new Copy.ReturnedToOwner(jan, november25);
        Copy wished = new Copy.Wishlist();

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
}
