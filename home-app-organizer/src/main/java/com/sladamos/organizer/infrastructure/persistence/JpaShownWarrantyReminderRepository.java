package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.warranty.ShownWarrantyReminderRepository;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaShownWarrantyReminderRepository implements ShownWarrantyReminderRepository {

    private final ShownWarrantyReminderJpaEntityRepository shownWarrantyReminderJpaEntityRepository;

    public JpaShownWarrantyReminderRepository(
            ShownWarrantyReminderJpaEntityRepository shownWarrantyReminderJpaEntityRepository) {
        this.shownWarrantyReminderJpaEntityRepository = shownWarrantyReminderJpaEntityRepository;
    }

    @Override
    public Optional<LocalDateTime> shownAt(WarrantyId warrantyId) {
        return shownWarrantyReminderJpaEntityRepository
                .findById(warrantyId.value())
                .map(ShownWarrantyReminderJpaEntity::getShownAt);
    }

    @Override
    public void markShown(WarrantyId warrantyId, LocalDateTime time) {
        ShownWarrantyReminderJpaEntity entity = shownWarrantyReminderJpaEntityRepository
                .findById(warrantyId.value())
                .orElseGet(() -> new ShownWarrantyReminderJpaEntity(warrantyId.value()));
        entity.setShownAt(time);
        shownWarrantyReminderJpaEntityRepository.save(entity);
    }
}
