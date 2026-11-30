package com.sladamos.book.domain;

import java.util.Optional;

public sealed interface Copy permits Copy.OnShelf, Copy.LentTo, Copy.BorrowedFrom, Copy.Wishlist {

    CopyStatus status();

    default Optional<Person> person() {
        return Optional.empty();
    }

    default Copy lendTo(Person borrower) {
        throw new BookRuleViolationException("book.copy.lend.notOnShelf");
    }

    default Copy returnFromBorrower() {
        throw new BookRuleViolationException("book.copy.return.notLent");
    }

    default Copy borrowFrom(Person owner) {
        throw new BookRuleViolationException("book.copy.borrow.notOnWishlist");
    }

    default Copy giveBackToOwner() {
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
        public Copy lendTo(Person borrower) {
            return new LentTo(borrower);
        }
    }

    record LentTo(Person borrower) implements Copy {

        public LentTo {
            if (borrower == null) {
                throw new InvalidValueException("book.validation.person");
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
        public Copy returnFromBorrower() {
            return new OnShelf();
        }
    }

    record BorrowedFrom(Person owner) implements Copy {

        public BorrowedFrom {
            if (owner == null) {
                throw new InvalidValueException("book.validation.person");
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
        public Copy giveBackToOwner() {
            return new Wishlist();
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
        public Copy borrowFrom(Person owner) {
            return new BorrowedFrom(owner);
        }

        @Override
        public Copy acquire() {
            return new OnShelf();
        }
    }
}
