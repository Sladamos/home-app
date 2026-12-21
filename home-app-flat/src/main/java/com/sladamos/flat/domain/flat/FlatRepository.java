package com.sladamos.flat.domain.flat;

import java.util.List;
import java.util.Optional;

public interface FlatRepository {

    List<Flat> keptFromNewest();

    List<Flat> trashed();

    Optional<Flat> findById(FlatId id);

    Flat get(FlatId id);

    void save(Flat flat);

    void remove(FlatId id);
}
