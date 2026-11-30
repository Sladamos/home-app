package com.sladamos.book.domain.copy;

public enum CopyStatus {
    ON_SHELF,
    LENT_TO,
    BORROWED_FROM,
    RETURNED_TO_OWNER,
    WISHLIST;

    public CopyState restore(Person person, CopyDate copySince) {
        return switch (this) {
            case ON_SHELF -> new CopyOnShelf();
            case LENT_TO -> new CopyLentTo(person, copySince);
            case BORROWED_FROM -> new CopyBorrowedFrom(person, copySince);
            case RETURNED_TO_OWNER -> new CopyReturnedToOwner(person, copySince);
            case WISHLIST -> new CopyOnWishlist();
        };
    }
}
