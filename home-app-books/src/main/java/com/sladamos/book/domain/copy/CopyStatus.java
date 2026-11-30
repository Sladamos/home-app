package com.sladamos.book.domain.copy;

public enum CopyStatus {
    ON_SHELF {
        @Override
        public Copy restore(Person person, CopyDate copySince) {
            return new Copy.OnShelf();
        }
    },
    LENT_TO {
        @Override
        public Copy restore(Person person, CopyDate copySince) {
            return new Copy.LentTo(person, copySince);
        }
    },
    BORROWED_FROM {
        @Override
        public Copy restore(Person person, CopyDate copySince) {
            return new Copy.BorrowedFrom(person, copySince);
        }
    },
    RETURNED_TO_OWNER {
        @Override
        public Copy restore(Person person, CopyDate copySince) {
            return new Copy.ReturnedToOwner(person, copySince);
        }
    },
    WISHLIST {
        @Override
        public Copy restore(Person person, CopyDate copySince) {
            return new Copy.Wishlist();
        }
    };

    public abstract Copy restore(Person person, CopyDate copySince);
}
