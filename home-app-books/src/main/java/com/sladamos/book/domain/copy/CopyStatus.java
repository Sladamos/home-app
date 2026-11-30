package com.sladamos.book.domain.copy;

public enum CopyStatus {
    ON_SHELF {
        @Override
        public Copy restore(Person person, ReturnDate returnedOn) {
            return new Copy.OnShelf();
        }
    },
    LENT_TO {
        @Override
        public Copy restore(Person person, ReturnDate returnedOn) {
            return new Copy.LentTo(person);
        }
    },
    BORROWED_FROM {
        @Override
        public Copy restore(Person person, ReturnDate returnedOn) {
            return new Copy.BorrowedFrom(person);
        }
    },
    RETURNED_TO_OWNER {
        @Override
        public Copy restore(Person person, ReturnDate returnedOn) {
            return new Copy.ReturnedToOwner(person, returnedOn);
        }
    },
    WISHLIST {
        @Override
        public Copy restore(Person person, ReturnDate returnedOn) {
            return new Copy.Wishlist();
        }
    };

    public abstract Copy restore(Person person, ReturnDate returnedOn);
}
