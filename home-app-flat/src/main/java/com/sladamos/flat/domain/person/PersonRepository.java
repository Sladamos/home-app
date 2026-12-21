package com.sladamos.flat.domain.person;

import java.util.List;

public interface PersonRepository {

    List<NamedPerson> all();

    void save(NamedPerson person);
}
