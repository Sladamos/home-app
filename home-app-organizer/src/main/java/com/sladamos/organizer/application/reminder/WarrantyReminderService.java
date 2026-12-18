package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.warranty.ShownWarrantyReminderRepository;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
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
    public List<RemindedWarranty> waiting(LocalDateTime now, LocalTime usualHour) {
        return warrantyRepository.active().stream()
                .filter(warranty -> waitsForReminder(warranty, now, usualHour))
                .map(this::remindedWarranty)
                .toList();
    }

    public void markShown(List<RemindedWarranty> warranties, LocalDateTime time) {
        warranties.forEach(warranty -> shownWarrantyReminderRepository.markShown(warranty.id(), time));
    }

    private boolean waitsForReminder(Warranty warranty, LocalDateTime now, LocalTime usualHour) {
        Optional<LocalDateTime> planned = warranty.waitingReminder(now, usualHour);
        Optional<LocalDateTime> shownAt = shownWarrantyReminderRepository.shownAt(warranty.id());
        return planned.filter(
                        time -> shownAt.filter(shown -> !shown.isBefore(time)).isEmpty())
                .isPresent();
    }

    private RemindedWarranty remindedWarranty(Warranty warranty) {
        return new RemindedWarranty(
                warranty.id(),
                warranty.details().name().value(),
                warranty.term().validUntil());
    }
}
