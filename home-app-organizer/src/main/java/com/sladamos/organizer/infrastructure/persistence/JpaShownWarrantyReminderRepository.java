package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.reminder.ShownReminders;
import com.sladamos.organizer.domain.warranty.ShownWarrantyReminderRepository;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaShownWarrantyReminderRepository implements ShownWarrantyReminderRepository {

    private final ShownWarrantyReminderJpaEntityRepository shownWarrantyReminderJpaEntityRepository;
    private final OrganizerChanges organizerChanges;
    private final KeptRead<ShownReminders<WarrantyId>> keptShown = new KeptRead<>();

    public JpaShownWarrantyReminderRepository(
            ShownWarrantyReminderJpaEntityRepository shownWarrantyReminderJpaEntityRepository,
            OrganizerChanges organizerChanges) {
        this.shownWarrantyReminderJpaEntityRepository = shownWarrantyReminderJpaEntityRepository;
        this.organizerChanges = organizerChanges;
    }

    @Override
    public ShownReminders<WarrantyId> shown() {
        Optional<Long> version = organizerChanges.version();
        return keptShown.valueFor(version, this::readShown);
    }

    private ShownReminders<WarrantyId> readShown() {
        Map<WarrantyId, LocalDateTime> shownTimes = shownWarrantyReminderJpaEntityRepository.findAll().stream()
                .collect(Collectors.toMap(
                        shown -> new WarrantyId(shown.getWarrantyId()), ShownWarrantyReminderJpaEntity::getShownAt));
        return new ShownReminders<>(shownTimes);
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
