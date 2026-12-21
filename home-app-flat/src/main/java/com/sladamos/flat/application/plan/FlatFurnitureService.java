package com.sladamos.flat.application.plan;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.application.PutOutcome;
import com.sladamos.flat.domain.plan.OwnFurniture;
import com.sladamos.flat.domain.plan.OwnFurnitureRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatFurnitureService {

    private final OwnFurnitureRepository ownFurnitureRepository;

    public FlatFurnitureService(OwnFurnitureRepository ownFurnitureRepository) {
        this.ownFurnitureRepository = ownFurnitureRepository;
    }

    @FlatTransactional(readOnly = true)
    public List<OwnFurniture> all() {
        return ownFurnitureRepository.fromNewest();
    }

    public PutOutcome put(OwnFurniture furniture) {
        boolean existed = ownFurnitureRepository.exists(furniture.id());
        ownFurnitureRepository.save(furniture);
        return existed ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void remove(UUID id) {
        ownFurnitureRepository.remove(id);
    }
}
