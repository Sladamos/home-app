package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.warranty.WarrantyId;
import java.time.LocalDate;

public record RemindedWarranty(WarrantyId id, String name, LocalDate validUntil) {}
