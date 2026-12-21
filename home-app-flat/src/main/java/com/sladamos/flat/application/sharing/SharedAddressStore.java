package com.sladamos.flat.application.sharing;

import java.util.Optional;

public interface SharedAddressStore {

    Optional<SharedDatabaseAddress> saved();

    void save(SharedDatabaseAddress address);

    void forget();
}
