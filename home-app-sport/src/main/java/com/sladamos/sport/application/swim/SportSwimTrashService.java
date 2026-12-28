package com.sladamos.sport.application.swim;

import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimId;
import com.sladamos.sport.domain.swim.SwimRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportSwimTrashService {

    private final SwimRepository swimRepository;
    private final SwimViewMapper swimViewMapper;
    private final Clock clock;

    public SportSwimTrashService(
            SwimRepository swimRepository, SwimViewMapper swimViewMapper, @Qualifier("sportClock") Clock clock) {
        this.swimRepository = swimRepository;
        this.swimViewMapper = swimViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedSwimView> all() {
        return swimRepository.trashed().stream()
                .map(swimViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(SwimId id) {
        Swim swim = swimRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Swim trashed = swim.trashed(today);
        swimRepository.save(trashed);
    }

    public void restore(SwimId id) {
        Swim swim = swimRepository.get(id);
        Swim restored = swim.restored();
        swimRepository.save(restored);
    }

    public void empty() {
        List<Swim> trashed = swimRepository.trashed();
        trashed.stream().map(Swim::id).forEach(swimRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Swim> trashed = swimRepository.trashed();
        trashed.stream()
                .filter(swim -> swim.trash().isDueForPurge(today))
                .map(Swim::id)
                .forEach(swimRepository::remove);
    }
}
