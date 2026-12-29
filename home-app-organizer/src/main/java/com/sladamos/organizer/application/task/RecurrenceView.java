package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "OrganizerRecurrenceView",
        requiredProperties = {"kind", "quietAtNight"})
public record RecurrenceView(RecurrenceKind kind, Integer everyCount, PeriodUnit everyUnit, boolean quietAtNight) {}
