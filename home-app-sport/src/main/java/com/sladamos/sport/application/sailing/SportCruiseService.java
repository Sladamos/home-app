package com.sladamos.sport.application.sailing;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseDetails;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.CruiseRepository;
import com.sladamos.sport.domain.sailing.LogbookEntry;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportCruiseService {

    private final CruiseRepository cruiseRepository;
    private final SailingViewMapper sailingViewMapper;

    public SportCruiseService(CruiseRepository cruiseRepository, SailingViewMapper sailingViewMapper) {
        this.cruiseRepository = cruiseRepository;
        this.sailingViewMapper = sailingViewMapper;
    }

    @Transactional(readOnly = true)
    public List<CruiseView> all() {
        return cruiseRepository.active().stream()
                .map(sailingViewMapper::cruiseViewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public CruiseView cruise(CruiseId id) {
        Cruise cruise = cruiseRepository.get(id);
        return sailingViewMapper.cruiseViewOf(cruise);
    }

    public PutOutcome put(PutCruiseCommand command) {
        Optional<Cruise> existing = cruiseRepository.findById(command.id());
        Cruise cruise = existing.map(known -> known.changed(command.details()))
                .orElseGet(
                        () -> new Cruise(command.id(), command.details(), List.of(), new TrashMark(Optional.empty())));
        cruiseRepository.save(cruise);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeCruiseCommand command) {
        Cruise cruise = cruiseRepository.get(command.id());
        CruiseDetails details = command.changes().appliedTo(cruise.details());
        Cruise changed = cruise.changed(details);
        cruiseRepository.save(changed);
    }

    public PutOutcome putEntry(PutLogbookEntryCommand command) {
        Cruise cruise = cruiseRepository.get(command.cruiseId());
        LogbookEntry entry = command.entry();
        Optional<CruiseId> holder = cruiseRepository.holderOf(entry.id());
        if (holder.filter(known -> !known.equals(cruise.id())).isPresent()) {
            throw new SportRuleViolationException("sport.logbook.elsewhere");
        }
        Cruise written = cruise.withEntry(entry);
        cruiseRepository.save(written);
        return holder.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void removeEntry(RemoveLogbookEntryCommand command) {
        Cruise cruise = cruiseRepository.get(command.cruiseId());
        Cruise written = cruise.withoutEntry(command.entryId());
        cruiseRepository.save(written);
    }
}
