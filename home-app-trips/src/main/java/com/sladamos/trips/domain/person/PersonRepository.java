package com.sladamos.trips.domain.person;

import java.util.List;

public interface PersonRepository {

    List<Person> all();

    /** Keeps the given people active and marks everyone else as gone, so their old payments keep a name. */
    void keepOnly(List<Person> people);
}
