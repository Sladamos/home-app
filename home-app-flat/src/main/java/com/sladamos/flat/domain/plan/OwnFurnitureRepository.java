package com.sladamos.flat.domain.plan;

import java.util.List;
import java.util.UUID;

public interface OwnFurnitureRepository {

    List<OwnFurniture> fromNewest();

    boolean exists(UUID id);

    void save(OwnFurniture furniture);

    void remove(UUID id);
}
