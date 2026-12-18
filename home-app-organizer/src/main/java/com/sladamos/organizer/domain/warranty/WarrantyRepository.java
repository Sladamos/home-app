package com.sladamos.organizer.domain.warranty;

import java.util.List;
import java.util.Optional;

public interface WarrantyRepository {

    List<Warranty> all();

    List<Warranty> active();

    List<Warranty> trashed();

    Optional<Warranty> findById(WarrantyId id);

    Warranty get(WarrantyId id);

    void save(Warranty warranty);

    void remove(WarrantyId id);
}
