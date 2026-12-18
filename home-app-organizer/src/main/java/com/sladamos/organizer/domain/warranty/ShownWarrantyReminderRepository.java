package com.sladamos.organizer.domain.warranty;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ShownWarrantyReminderRepository {

    Optional<LocalDateTime> shownAt(WarrantyId warrantyId);

    void markShown(WarrantyId warrantyId, LocalDateTime time);
}
