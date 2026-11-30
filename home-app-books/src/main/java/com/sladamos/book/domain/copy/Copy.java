package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Optional;

public sealed interface Copy permits Copy.OnShelf, Copy.LentTo, Copy.BorrowedFrom, Copy.ReturnedToOwner, Copy.Wishlist {

    CopyStatus status();

    default Optional<Person> person() {
        return Optional.empty();
    }

    default Optional<CopyDate> since() {
        return Optional.empty();
    }

    default Copy lendTo(Person borrower, CopyDate lentOn) {
        throw new BookRuleViolationException("book.copy.lend.notOnShelf");
    }

    default Copy returnFromBorrower() {
        throw new BookRuleViolationException("book.copy.return.notLent");
    }

    default Copy borrowFrom(Person owner, CopyDate borrowedOn) {
        throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
    }

    default Copy giveBackToOwner(CopyDate givenBackOn) {
        throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
    }

    default Copy acquire() {
        throw new BookRuleViolationException("book.copy.acquire.alreadyOwned");
    }

    record OnShelf() implements Copy {

        @Override
        public CopyStatus status() {
            return CopyStatus.ON_SHELF;
        }

        @Override
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            return new LentTo(borrower, lentOn);
        }
    }

    record LentTo(Person borrower, CopyDate lentOn) implements Copy {

        public LentTo {
            if (borrower == null) {
                throw new InvalidValueException("book.validation.person");
            }
            if (lentOn == null) {
                throw new InvalidValueException("book.validation.copyDate");
            }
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

    record BorrowedFrom(Person owner, CopyDate borrowedOn) implements Copy {

        public BorrowedFrom {
            if (owner == null) {
                throw new InvalidValueException("book.validation.person");
            }
            if (borrowedOn == null) {
                throw new InvalidValueException("book.validation.copyDate");
            }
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

    record ReturnedToOwner(Person owner, CopyDate givenBackOn) implements Copy {

        public ReturnedToOwner {
            if (owner == null) {
                throw new InvalidValueException("book.validation.person");
            }
            if (givenBackOn == null) {
                throw new InvalidValueException("book.validation.copyDate");
            }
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

    record Wishlist() implements Copy {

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
