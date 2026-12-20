package com.sladamos.organizer.application.checklist;

import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerChecklistTrashService {

    private final ChecklistRepository checklistRepository;
    private final ChecklistViewMapper checklistViewMapper;
    private final Clock clock;

    public OrganizerChecklistTrashService(
            ChecklistRepository checklistRepository,
            ChecklistViewMapper checklistViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.checklistRepository = checklistRepository;
        this.checklistViewMapper = checklistViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedChecklistView> all() {
        return checklistRepository.trashed().stream()
                .map(checklistViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(ChecklistId id) {
        Checklist checklist = checklistRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Checklist trashed = checklist.trashed(today);
        checklistRepository.save(trashed);
    }

    public void restore(ChecklistId id) {
        Checklist checklist = checklistRepository.get(id);
        Checklist restored = checklist.restored();
        checklistRepository.save(restored);
    }

    public void empty() {
        List<Checklist> trashed = checklistRepository.trashed();
        trashed.stream().map(Checklist::id).forEach(checklistRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Checklist> trashed = checklistRepository.trashed();
        trashed.stream()
                .filter(checklist -> checklist.isDueForPurge(today))
                .map(Checklist::id)
                .forEach(checklistRepository::remove);
    }
}
