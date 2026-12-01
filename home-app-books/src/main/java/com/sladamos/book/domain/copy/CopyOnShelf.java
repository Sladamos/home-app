package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.util.Optional;

public final class CopyOnShelf implements CopyState {

    @Override
    public CopyStatus status() {
        return CopyStatus.ON_SHELF;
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
        return new CopyLentTo(borrower, lentOn);
    }

    @Override
    public CopyState returnFromBorrower() {
        throw new BookRuleViolationException("book.copy.return.notLent");
    }

    @Override
    public CopyState borrowFrom(Person lender, CopyDate borrowedOn) {
        throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
    }

    @Override
    public CopyState giveBackToOwner(CopyDate givenBackOn) {
        throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
    }

    @Override
    public CopyState acquire() {
        throw new BookRuleViolationException("book.copy.acquire.alreadyOwned");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CopyOnShelf;
    }

    @Override
    public int hashCode() {
        return status().hashCode();
    }
}
