package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.reminder.ShownReminders;
import com.sladamos.organizer.domain.warranty.ShownWarrantyReminderRepository;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WarrantyReminderService {

    private final WarrantyRepository warrantyRepository;
    private final ShownWarrantyReminderRepository shownWarrantyReminderRepository;

    public WarrantyReminderService(
            WarrantyRepository warrantyRepository, ShownWarrantyReminderRepository shownWarrantyReminderRepository) {
        this.warrantyRepository = warrantyRepository;
        this.shownWarrantyReminderRepository = shownWarrantyReminderRepository;
    }

    @Transactional(readOnly = true)
    public List<RemindedWarranty> waiting(ReminderMoment moment) {
        ShownReminders<WarrantyId> shown = shownWarrantyReminderRepository.shown();
        return warrantyRepository.active().stream()
                .filter(warranty -> shown.waits(warranty.id(), warranty.waitingReminder(moment)))
                .map(this::remindedWarranty)
                .toList();
    }

    public void markShown(List<RemindedWarranty> warranties, LocalDateTime time) {
        warranties.forEach(warranty -> shownWarrantyReminderRepository.markShown(warranty.id(), time));
    }

    private RemindedWarranty remindedWarranty(Warranty warranty) {
        return new RemindedWarranty(
                warranty.id(),
                warranty.details().name().value(),
                warranty.term().validUntil());
    }
}
