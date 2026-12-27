package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.CruiseRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportCruiseTrashService {

    private final CruiseRepository cruiseRepository;
    private final SailingViewMapper sailingViewMapper;
    private final Clock clock;

    public SportCruiseTrashService(
            CruiseRepository cruiseRepository,
            SailingViewMapper sailingViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.cruiseRepository = cruiseRepository;
        this.sailingViewMapper = sailingViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedCruiseView> all() {
        return cruiseRepository.trashed().stream()
                .map(sailingViewMapper::trashedCruiseViewOf)
                .toList();
    }

    public void moveToTrash(CruiseId id) {
        Cruise cruise = cruiseRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Cruise trashed = cruise.trashed(today);
        cruiseRepository.save(trashed);
    }

    public void restore(CruiseId id) {
        Cruise cruise = cruiseRepository.get(id);
        Cruise restored = cruise.restored();
        cruiseRepository.save(restored);
    }

    public void empty() {
        List<Cruise> trashed = cruiseRepository.trashed();
        trashed.stream().map(Cruise::id).forEach(cruiseRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Cruise> trashed = cruiseRepository.trashed();
        trashed.stream()
                .filter(cruise -> cruise.trash().isDueForPurge(today))
                .map(Cruise::id)
                .forEach(cruiseRepository::remove);
    }
}
