package com.sladamos.book.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CopyTest {

    private final Person jan = new Person("Jan");

    @Test
    void shouldLendCopyFromShelf() {
        Copy lent = new Copy.OnShelf().lendTo(jan);

        assertThat(lent.status()).isEqualTo(CopyStatus.LENT_TO);
        assertThat(lent.person()).contains(jan);
    }

    @Test
    void shouldPutLentCopyBackOnShelfWhenReturned() {
        Copy returned = new Copy.LentTo(jan).returnFromBorrower();

        assertThat(returned.status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(returned.person()).isEmpty();
    }

    @Test
    void shouldBorrowCopyFromWishlist() {
        Copy borrowed = new Copy.Wishlist().borrowFrom(jan);

        assertThat(borrowed.status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(borrowed.person()).contains(jan);
    }

    @Test
    void shouldMoveBorrowedCopyBackToWishlistWhenGivenBack() {
        assertThat(new Copy.BorrowedFrom(jan).giveBackToOwner().status()).isEqualTo(CopyStatus.WISHLIST);
    }

    @Test
    void shouldPutCopyOnShelfWhenAcquiredFromWishlistOrBorrowed() {
        assertThat(new Copy.Wishlist().acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(new Copy.BorrowedFrom(jan).acquire().status()).isEqualTo(CopyStatus.ON_SHELF);
    }

    @Test
    void shouldNotLendCopyThatIsNotOnShelf() {
        assertThatThrownBy(() -> new Copy.LentTo(jan).lendTo(jan))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.lend.notOnShelf");
        assertThatThrownBy(() -> new Copy.Wishlist().lendTo(jan)).isInstanceOf(BookRuleViolationException.class);
        assertThatThrownBy(() -> new Copy.BorrowedFrom(jan).lendTo(jan)).isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldNotReturnCopyThatIsNotLent() {
        assertThatThrownBy(() -> new Copy.OnShelf().returnFromBorrower())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.return.notLent");
    }

    @Test
    void shouldBorrowOnlyBookFromWishlist() {
        assertThatThrownBy(() -> new Copy.OnShelf().borrowFrom(jan))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.borrow.notOnWishlist");
    }

    @Test
    void shouldGiveBackOnlyBorrowedCopy() {
        assertThatThrownBy(() -> new Copy.OnShelf().giveBackToOwner())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.giveBack.notBorrowed");
    }

    @Test
    void shouldNotAcquireOwnedCopy() {
        assertThatThrownBy(() -> new Copy.OnShelf().acquire())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.acquire.alreadyOwned");
        assertThatThrownBy(() -> new Copy.LentTo(jan).acquire()).isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldRequirePersonForLentAndBorrowedCopies() {
        assertThatThrownBy(() -> new Copy.LentTo(null)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new Copy.BorrowedFrom(null)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldExposeTranslationKeyOfRejectedTransition() {
        assertThatThrownBy(() -> new Copy.OnShelf().acquire())
                .isInstanceOfSatisfying(
                        BookRuleViolationException.class,
                        exception -> assertThat(exception.messageKey()).isEqualTo("book.copy.acquire.alreadyOwned"));
    }
}
