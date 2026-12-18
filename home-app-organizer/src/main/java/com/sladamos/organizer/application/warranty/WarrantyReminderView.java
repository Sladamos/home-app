package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.task.PeriodUnit;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(
        name = "OrganizerWarrantyReminderView",
        requiredProperties = {"beforeCount", "beforeUnit", "day"})
public record WarrantyReminderView(int beforeCount, PeriodUnit beforeUnit, LocalDate day) {}
