package com.sladamos.book.domain.copy;

public enum CopyStatus {
    ON_SHELF,
    LENT_TO,
    BORROWED_FROM,
    RETURNED_TO_OWNER,
    WISHLIST;

    public Copy restore(Person person, CopyDate copySince) {
        return switch (this) {
            case ON_SHELF -> new Copy.OnShelf();
            case LENT_TO -> new Copy.LentTo(person, copySince);
            case BORROWED_FROM -> new Copy.BorrowedFrom(person, copySince);
            case RETURNED_TO_OWNER -> new Copy.ReturnedToOwner(person, copySince);
            case WISHLIST -> new Copy.Wishlist();
        };
    }
}
