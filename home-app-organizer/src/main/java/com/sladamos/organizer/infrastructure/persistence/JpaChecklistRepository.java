package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistItem;
import com.sladamos.organizer.domain.checklist.ChecklistRepository;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaChecklistRepository implements ChecklistRepository {

    private final ChecklistJpaEntityRepository checklistJpaEntityRepository;
    private final ChecklistItemJpaEntityRepository checklistItemJpaEntityRepository;
    private final ChecklistPersistenceMapper checklistPersistenceMapper;

    public JpaChecklistRepository(
            ChecklistJpaEntityRepository checklistJpaEntityRepository,
            ChecklistItemJpaEntityRepository checklistItemJpaEntityRepository,
            ChecklistPersistenceMapper checklistPersistenceMapper) {
        this.checklistJpaEntityRepository = checklistJpaEntityRepository;
        this.checklistItemJpaEntityRepository = checklistItemJpaEntityRepository;
        this.checklistPersistenceMapper = checklistPersistenceMapper;
    }

    @Override
    public List<Checklist> allFromOldest() {
        List<ChecklistJpaEntity> entities = checklistJpaEntityRepository.findAllByOrderByEntryNumberAsc();
        return withItems(entities);
    }

    @Override
    public List<Checklist> keptFromNewest() {
        List<ChecklistJpaEntity> entities =
                checklistJpaEntityRepository.findAllByTrashedOnIsNullOrderByEntryNumberDesc();
        return withItems(entities);
    }

    @Override
    public List<Checklist> trashed() {
        List<ChecklistJpaEntity> entities =
                checklistJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
        return withItems(entities);
    }

    @Override
    public Optional<Checklist> findById(ChecklistId id) {
        List<ChecklistJpaEntity> entities =
                checklistJpaEntityRepository.findById(id.value()).stream().toList();
        return withItems(entities).stream().findFirst();
    }

    @Override
    public Checklist get(ChecklistId id) {
        return findById(id).orElseThrow(() -> new OrganizerNotFoundException("organizer.checklist.notFound"));
    }

    @Override
    public void save(Checklist checklist) {
        UUID id = checklist.id().value();
        ChecklistJpaEntity entity =
                checklistJpaEntityRepository.findById(id).orElseGet(() -> new ChecklistJpaEntity(id));
        checklistPersistenceMapper.copy(checklist, entity);
        checklistJpaEntityRepository.saveAndFlush(entity);
        saveItems(checklist);
    }

    @Override
    public void remove(ChecklistId id) {
        List<ChecklistItemJpaEntity> items = itemsOf(List.of(id.value()));
        checklistItemJpaEntityRepository.deleteAll(items);
        checklistItemJpaEntityRepository.flush();
        checklistJpaEntityRepository.deleteById(id.value());
        checklistJpaEntityRepository.flush();
    }

    private void saveItems(Checklist checklist) {
        UUID checklistId = checklist.id().value();
        Map<UUID, ChecklistItemJpaEntity> removed = new LinkedHashMap<>();
        itemsOf(List.of(checklistId)).forEach(entity -> removed.put(entity.getId(), entity));
        for (ChecklistItem item : checklist.items().items()) {
            UUID itemId = item.id().value();
            ChecklistItemJpaEntity entity =
                    Optional.ofNullable(removed.remove(itemId)).orElseGet(() -> new ChecklistItemJpaEntity(itemId));
            entity.setChecklistId(checklistId);
            checklistPersistenceMapper.copyItem(item, entity);
            checklistItemJpaEntityRepository.save(entity);
        }
        checklistItemJpaEntityRepository.deleteAll(removed.values());
        checklistItemJpaEntityRepository.flush();
    }

    private List<Checklist> withItems(List<ChecklistJpaEntity> entities) {
        List<UUID> ids = entities.stream().map(ChecklistJpaEntity::getId).toList();
        Map<UUID, List<ChecklistItemJpaEntity>> itemsByList =
                itemsOf(ids).stream().collect(Collectors.groupingBy(ChecklistItemJpaEntity::getChecklistId));
        return entities.stream()
                .map(entity -> {
                    List<ChecklistItemJpaEntity> items = itemsByList.getOrDefault(entity.getId(), List.of());
                    return checklistPersistenceMapper.toChecklist(entity, items);
                })
                .toList();
    }

    private List<ChecklistItemJpaEntity> itemsOf(List<UUID> checklistIds) {
        return checklistItemJpaEntityRepository.findAllByChecklistIdInOrderByPositionAscEntryNumberAsc(checklistIds);
    }
}
