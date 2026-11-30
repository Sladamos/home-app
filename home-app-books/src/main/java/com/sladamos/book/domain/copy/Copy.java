package com.sladamos.book.domain.copy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Optional;

public sealed interface Copy permits Copy.OnShelf, Copy.LentTo, Copy.BorrowedFrom, Copy.ReturnedToOwner, Copy.Wishlist {

    CopyStatus status();

    Optional<Person> person();

    Optional<CopyDate> since();

    Copy lendTo(Person borrower, CopyDate lentOn);

    Copy returnFromBorrower();

    Copy borrowFrom(Person lender, CopyDate borrowedOn);

    Copy giveBackToOwner(CopyDate givenBackOn);

    Copy acquire();

    record OnShelf() implements Copy {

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
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            return new LentTo(borrower, lentOn);
        }

        @Override
        public Copy returnFromBorrower() {
            throw new BookRuleViolationException("book.copy.return.notLent");
        }

        @Override
        public Copy borrowFrom(Person lender, CopyDate borrowedOn) {
            throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
        }

        @Override
        public Copy giveBackToOwner(CopyDate givenBackOn) {
            throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
        }

        @Override
        public Copy acquire() {
            throw new BookRuleViolationException("book.copy.acquire.alreadyOwned");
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
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            throw new BookRuleViolationException("book.copy.lend.notOnShelf");
        }

        @Override
        public Copy returnFromBorrower() {
            return new OnShelf();
        }

        @Override
        public Copy borrowFrom(Person lender, CopyDate borrowedOn) {
            throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
        }

        @Override
        public Copy giveBackToOwner(CopyDate givenBackOn) {
            throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
        }

        @Override
        public Copy acquire() {
            throw new BookRuleViolationException("book.copy.acquire.alreadyOwned");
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
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            throw new BookRuleViolationException("book.copy.lend.notOnShelf");
        }

        @Override
        public Copy returnFromBorrower() {
            throw new BookRuleViolationException("book.copy.return.notLent");
        }

        @Override
        public Copy borrowFrom(Person lender, CopyDate borrowedOn) {
            throw new BookRuleViolationException("book.copy.borrow.alreadyHeld");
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
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            throw new BookRuleViolationException("book.copy.lend.notOnShelf");
        }

        @Override
        public Copy returnFromBorrower() {
            throw new BookRuleViolationException("book.copy.return.notLent");
        }

        @Override
        public Copy borrowFrom(Person lender, CopyDate borrowedOn) {
            return new BorrowedFrom(lender, borrowedOn);
        }

        @Override
        public Copy giveBackToOwner(CopyDate givenBackOn) {
            throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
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
        public Optional<Person> person() {
            return Optional.empty();
        }

        @Override
        public Optional<CopyDate> since() {
            return Optional.empty();
        }

        @Override
        public Copy lendTo(Person borrower, CopyDate lentOn) {
            throw new BookRuleViolationException("book.copy.lend.notOnShelf");
        }

        @Override
        public Copy returnFromBorrower() {
            throw new BookRuleViolationException("book.copy.return.notLent");
        }

        @Override
        public Copy borrowFrom(Person lender, CopyDate borrowedOn) {
            return new BorrowedFrom(lender, borrowedOn);
        }

        @Override
        public Copy giveBackToOwner(CopyDate givenBackOn) {
            throw new BookRuleViolationException("book.copy.giveBack.notBorrowed");
        }

        @Override
        public Copy acquire() {
            return new OnShelf();
        }
    }
}
