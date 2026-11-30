package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Objects;
import java.util.Optional;

public final class CopyLentTo implements CopyState {

    private final Person borrower;
    private final CopyDate lentOn;

    public CopyLentTo(Person borrower, CopyDate lentOn) {
        if (borrower == null) {
            throw new InvalidValueException("book.validation.person");
        }
        if (lentOn == null) {
            throw new InvalidValueException("book.validation.copyDate");
        }
        this.borrower = borrower;
        this.lentOn = lentOn;
    }

    @Override
    public CopyStatus status() {
        return CopyStatus.LENT_TO;
    }

    @Override
    public Optional<Person> person() {
        return Optional.of(borrower);
    }

    @Override
    public Optional<CopyDate> since() {
        return Optional.of(lentOn);
    }

    @Override
    public CopyState lendTo(Person borrower, CopyDate lentOn) {
        throw new BookRuleViolationException("book.copy.lend.notOnShelf");
    }

    @Override
    public CopyState returnFromBorrower() {
        return new CopyOnShelf();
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
        return other instanceof CopyLentTo that && borrower.equals(that.borrower) && lentOn.equals(that.lentOn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(borrower, lentOn);
    }
}
