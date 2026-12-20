package com.sladamos.organizer.application.checklist;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistItems;
import com.sladamos.organizer.domain.checklist.ChecklistRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerChecklistService {

    private final ChecklistRepository checklistRepository;
    private final ChecklistViewMapper checklistViewMapper;
    private final Clock clock;

    public OrganizerChecklistService(
            ChecklistRepository checklistRepository,
            ChecklistViewMapper checklistViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.checklistRepository = checklistRepository;
        this.checklistViewMapper = checklistViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ChecklistView> all() {
        return checklistRepository.keptFromNewest().stream()
                .map(checklistViewMapper::viewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChecklistView checklist(ChecklistId id) {
        Checklist checklist = checklistRepository.get(id);
        return checklistViewMapper.viewOf(checklist);
    }

    public PutOutcome put(PutChecklistCommand command) {
        Optional<Checklist> existing = checklistRepository.findById(command.id());
        Checklist checklist =
                existing.map(known -> known.edited(command.details())).orElseGet(() -> added(command));
        checklistRepository.save(checklist);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeChecklistCommand command) {
        Checklist checklist = checklistRepository.get(command.id());
        Checklist changed = checklist.changed(command.changes());
        checklistRepository.save(changed);
    }

    public void archive(ChecklistId id) {
        Checklist checklist = checklistRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Checklist archived = checklist.archived(today);
        checklistRepository.save(archived);
    }

    public void unarchive(ChecklistId id) {
        Checklist checklist = checklistRepository.get(id);
        Checklist unarchived = checklist.unarchived();
        checklistRepository.save(unarchived);
    }

    private Checklist added(PutChecklistCommand command) {
        ChecklistItems items = command.copiedId()
                .map(checklistRepository::get)
                .map(copied -> copied.items().copy())
                .orElseGet(() -> new ChecklistItems(List.of()));
        return new Checklist(command.id(), command.details(), items);
    }
}
