package com.sladamos.organizer.domain.checklist;

import java.util.List;
import java.util.Optional;

public interface ChecklistRepository {

    List<Checklist> allFromOldest();

    List<Checklist> keptFromNewest();

    List<Checklist> trashed();

    Optional<Checklist> findById(ChecklistId id);

    Checklist get(ChecklistId id);

    void save(Checklist checklist);

    void remove(ChecklistId id);
}
