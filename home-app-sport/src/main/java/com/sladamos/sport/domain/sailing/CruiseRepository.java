package com.sladamos.sport.domain.sailing;

import java.util.List;
import java.util.Optional;

public interface CruiseRepository {

    List<Cruise> all();

    List<Cruise> active();

    List<Cruise> trashed();

    Optional<Cruise> findById(CruiseId id);

    Cruise get(CruiseId id);

    Optional<CruiseId> holderOf(LogbookEntryId entryId);

    void save(Cruise cruise);

    void remove(CruiseId id);
}
