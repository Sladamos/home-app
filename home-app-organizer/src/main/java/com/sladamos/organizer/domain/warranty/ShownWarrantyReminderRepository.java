package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.reminder.ShownReminders;
import java.time.LocalDateTime;

public interface ShownWarrantyReminderRepository {

    ShownReminders<WarrantyId> shown();

    void markShown(WarrantyId warrantyId, LocalDateTime time);
}
