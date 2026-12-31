package com.sladamos.trips.domain.trash;

import com.sladamos.trips.domain.Change;
import java.time.LocalDate;
import java.util.List;

public interface TrashRepository {

    /** Trashed trips, and trashed parts of trips that are not in the trash themselves. */
    List<TrashedEntry> all();

    boolean moveToTrash(Change<TrashItem> change);

    boolean restore(Change<TrashItem> change);

    void removeTrashedOnOrBefore(LocalDate day);
}
