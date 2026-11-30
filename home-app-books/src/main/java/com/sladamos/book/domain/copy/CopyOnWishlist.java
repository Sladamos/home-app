package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.util.Optional;

public final class CopyOnWishlist implements CopyState {

    @Override
    public CopyStatus status() {
        return CopyStatus.WISHLIST;
    }

    @Override
    public Optional<Person> person() {
        return Optional.empty();
    }

    @Override
    public Optional<CopyDate> since() {
        return Optional.empty();
    }

    @Override
    public CopyState lendTo(Person borrower, CopyDate lentOn) {
        throw new BookRuleViolationException("book.copy.lend.notOnShelf");
    }

    @Override
    public CopyState returnFromBorrower() {
        throw new BookRuleViolationException("book.copy.return.notLent");
    }

    @Override
    public CopyState borrowFrom(Person lender, CopyDate borrowedOn) {
        return new CopyBorrowedFrom(lender, borrowedOn);
    }

    @Override
    public CopyState giveBackToOwner(CopyDate givenBackOn) {
        throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
    }

    @Override
    public CopyState acquire() {
        return new CopyOnShelf();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CopyOnWishlist;
    }

    @Override
    public int hashCode() {
        return status().hashCode();
    }
}
