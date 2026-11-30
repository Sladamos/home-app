package com.sladamos.book.domain.copy;

import java.util.Optional;

public interface CopyState {

    CopyStatus status();

    Optional<Person> person();

    Optional<CopyDate> since();

    CopyState lendTo(Person borrower, CopyDate lentOn);

    CopyState returnFromBorrower();

    CopyState borrowFrom(Person lender, CopyDate borrowedOn);

    CopyState giveBackToOwner(CopyDate givenBackOn);

    CopyState acquire();
}
