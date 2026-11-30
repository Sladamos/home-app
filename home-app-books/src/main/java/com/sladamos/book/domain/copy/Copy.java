package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Objects;
import java.util.Optional;

public abstract sealed class Copy
        permits Copy.OnShelf, Copy.LentTo, Copy.BorrowedFrom, Copy.ReturnedToOwner, Copy.Wishlist {

    public abstract CopyStatus status();

    public Optional<Person> person() {
        return Optional.empty();
    }

    public Optional<CopyDate> since() {
        return Optional.empty();
    }

    public Copy lendTo(Person borrower, CopyDate lentOn) {
        throw new BookRuleViolationException("book.copy.lend.notOnShelf");
    }

    public Copy returnFromBorrower() {
        throw new BookRuleViolationException("book.copy.return.notLent");
    }

    public Copy borrowFrom(Person owner, CopyDate borrowedOn) {
        throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
    }

    public Copy giveBackToOwner(CopyDate givenBackOn) {
        throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
    }

    public Copy acquire() {
        throw new BookRuleViolationException("book.copy.acquire.alreadyOwned");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Copy that
                && status() == that.status()
                && person().equals(that.person())
                && since().equals(that.since());
    }

    @Override
    public int hashCode() {
        return Objects.hash(status(), person(), since());
    }

    @Override
    public String toString() {
        return status()
                + person().map(person -> " " + person.name()).orElse("")
                + since().map(date -> " since " + date).orElse("");
    }

    public static final class OnShelf extends Copy {

        @Override
        public CopyStatus status() {
            return CopyStatus.ON_SHELF;
        }

        @Override
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            return new LentTo(borrower, lentOn);
        }
    }

    public static final class LentTo extends Copy {

        private final Person borrower;
        private final CopyDate lentOn;

        public LentTo(Person borrower, CopyDate lentOn) {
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
        public Copy returnFromBorrower() {
            return new OnShelf();
        }
    }

    public static final class BorrowedFrom extends Copy {

        private final Person owner;
        private final CopyDate borrowedOn;

        public BorrowedFrom(Person owner, CopyDate borrowedOn) {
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
        public Copy giveBackToOwner(CopyDate givenBackOn) {
            return new ReturnedToOwner(owner, givenBackOn);
        }

        @Override
        public Copy acquire() {
            return new OnShelf();
        }
    }

    public static final class ReturnedToOwner extends Copy {

        private final Person owner;
        private final CopyDate givenBackOn;

        public ReturnedToOwner(Person owner, CopyDate givenBackOn) {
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
        public Copy borrowFrom(Person lender, CopyDate borrowedOn) {
            return new BorrowedFrom(lender, borrowedOn);
        }

        @Override
        public Copy acquire() {
            return new OnShelf();
        }
    }

    public static final class Wishlist extends Copy {

        @Override
        public CopyStatus status() {
            return CopyStatus.WISHLIST;
        }

        @Override
        public Copy borrowFrom(Person owner, CopyDate borrowedOn) {
            return new BorrowedFrom(owner, borrowedOn);
        }

        @Override
        public Copy acquire() {
            return new OnShelf();
        }
    }
}
