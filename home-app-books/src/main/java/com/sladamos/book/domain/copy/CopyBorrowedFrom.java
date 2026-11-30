package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Objects;
import java.util.Optional;

public final class CopyBorrowedFrom implements CopyState {

    private final Person owner;
    private final CopyDate borrowedOn;

    public CopyBorrowedFrom(Person owner, CopyDate borrowedOn) {
        if (owner == null) {
            throw new InvalidValueException("book.validation.person");
        }
        if (borrowedOn == null) {
            throw new InvalidValueException("book.validation.copyDate");
        }
        this.owner = owner;
        this.borrowedOn = borrowedOn;
    }

    @Override
    public CopyStatus status() {
        return CopyStatus.BORROWED_FROM;
    }

    @Override
    public Optional<Person> person() {
        return Optional.of(owner);
    }

    @Override
    public Optional<CopyDate> since() {
        return Optional.of(borrowedOn);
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
        throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
    }

    @Override
    public CopyState giveBackToOwner(CopyDate givenBackOn) {
        return new CopyReturnedToOwner(owner, givenBackOn);
    }

    @Override
    public CopyState acquire() {
        return new CopyOnShelf();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CopyBorrowedFrom that && owner.equals(that.owner) && borrowedOn.equals(that.borrowedOn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(owner, borrowedOn);
    }
}
