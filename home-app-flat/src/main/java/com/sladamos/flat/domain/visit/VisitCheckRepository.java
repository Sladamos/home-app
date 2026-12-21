package com.sladamos.flat.domain.visit;

import java.util.List;

public interface VisitCheckRepository {

    List<VisitCheck> all();

    void save(VisitCheck check);

    void remove(VisitCheckId id);
}
