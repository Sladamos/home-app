package com.sladamos.sport.domain.swim;

import java.util.List;
import java.util.Optional;

public interface SwimRepository {

    List<Swim> all();

    List<Swim> active();

    List<Swim> trashed();

    Optional<Swim> findById(SwimId id);

    Swim get(SwimId id);

    void save(Swim swim);

    void remove(SwimId id);
}
