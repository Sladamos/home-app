package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Objects;
import java.util.Optional;

public final class CopyReturnedToOwner implements CopyState {

    private final Person owner;
    private final CopyDate givenBackOn;

    public CopyReturnedToOwner(Person owner, CopyDate givenBackOn) {
        if (owner == null) {
            throw new InvalidValueException("book.validation.person");
        }
        if (givenBackOn == null) {
            throw new InvalidValueException("book.validation.copyDate");
        }
        this.owner = owner;
        this.givenBackOn = givenBackOn;
    }

    @Override
    public CopyStatus status() {
        return CopyStatus.RETURNED_TO_OWNER;
    }

    @Override
    public Optional<Person> person() {
        return Optional.of(owner);
    }

    @Override
    public Optional<CopyDate> since() {
        return Optional.of(givenBackOn);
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
        return other instanceof CopyReturnedToOwner that
                && owner.equals(that.owner)
                && givenBackOn.equals(that.givenBackOn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(owner, givenBackOn);
    }
}
