package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.task.PeriodUnit;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OrganizerWarrantyReminderRequest")
public record WarrantyReminderRequest(Integer beforeCount, PeriodUnit beforeUnit) {}
