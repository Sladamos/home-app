package com.sladamos.flat.application.sharing;

import com.sladamos.flat.domain.person.Person;

public interface FlatConnection {

    Person currentPerson();

    SharedConnectionState state();

    void connect(SharedDatabaseAddress address);

    void disconnect();
}
