package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaWarrantyRepository implements WarrantyRepository {

    private final WarrantyJpaEntityRepository warrantyJpaEntityRepository;
    private final WarrantyPersistenceMapper warrantyPersistenceMapper;
    private final OrganizerChanges organizerChanges;
    private final KeptRead<List<Warranty>> keptActive = new KeptRead<>();

    public JpaWarrantyRepository(
            WarrantyJpaEntityRepository warrantyJpaEntityRepository,
            WarrantyPersistenceMapper warrantyPersistenceMapper,
            OrganizerChanges organizerChanges) {
        this.warrantyJpaEntityRepository = warrantyJpaEntityRepository;
        this.warrantyPersistenceMapper = warrantyPersistenceMapper;
        this.organizerChanges = organizerChanges;
    }

    @Override
    public List<Warranty> all() {
        return warrantyJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(warrantyPersistenceMapper::toWarranty)
                .toList();
    }

    @Override
    public List<Warranty> active() {
        Optional<Long> version = organizerChanges.version();
        return keptActive.valueFor(version, this::readActive);
    }

    private List<Warranty> readActive() {
        return warrantyJpaEntityRepository.findAllByTrashedOnIsNullOrderByEntryNumber().stream()
                .map(warrantyPersistenceMapper::toWarranty)
                .toList();
    }

    @Override
    public List<Warranty> trashed() {
        return warrantyJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(warrantyPersistenceMapper::toWarranty)
                .toList();
    }

    @Override
    public Optional<Warranty> findById(WarrantyId id) {
        return warrantyJpaEntityRepository.findById(id.value()).map(warrantyPersistenceMapper::toWarranty);
    }

    @Override
    public Warranty get(WarrantyId id) {
        return findById(id).orElseThrow(() -> new OrganizerNotFoundException("organizer.warranty.notFound"));
    }

    @Override
    public void save(Warranty warranty) {
        UUID id = warranty.id().value();
        WarrantyJpaEntity entity = warrantyJpaEntityRepository.findById(id).orElseGet(() -> new WarrantyJpaEntity(id));
        warrantyPersistenceMapper.copy(warranty, entity);
        warrantyJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(WarrantyId id) {
        warrantyJpaEntityRepository.deleteById(id.value());
        warrantyJpaEntityRepository.flush();
    }
}
