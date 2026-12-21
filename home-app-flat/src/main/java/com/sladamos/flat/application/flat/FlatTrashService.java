package com.sladamos.flat.application.flat;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.domain.flat.Flat;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatTrashService {

    private final FlatRepository flatRepository;
    private final FlatViewMapper flatViewMapper;
    private final Clock clock;

    public FlatTrashService(
            FlatRepository flatRepository, FlatViewMapper flatViewMapper, @Qualifier("flatClock") Clock clock) {
        this.flatRepository = flatRepository;
        this.flatViewMapper = flatViewMapper;
        this.clock = clock;
    }

    @FlatTransactional(readOnly = true)
    public List<TrashedFlatView> all() {
        return flatRepository.trashed().stream()
                .map(flatViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(FlatId id) {
        Flat flat = flatRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Flat trashed = flat.trashed(today);
        flatRepository.save(trashed);
    }

    public void restore(FlatId id) {
        Flat flat = flatRepository.get(id);
        Flat restored = flat.restored();
        flatRepository.save(restored);
    }

    public void empty() {
        List<Flat> trashed = flatRepository.trashed();
        trashed.stream().map(Flat::id).forEach(flatRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Flat> trashed = flatRepository.trashed();
        trashed.stream()
                .filter(flat -> flat.isDueForPurge(today))
                .map(Flat::id)
                .forEach(flatRepository::remove);
    }
}
