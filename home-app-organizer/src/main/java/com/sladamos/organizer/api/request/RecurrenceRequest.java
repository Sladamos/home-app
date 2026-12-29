package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OrganizerRecurrenceRequest")
public record RecurrenceRequest(RecurrenceKind kind, Integer everyCount, PeriodUnit everyUnit, Boolean quietAtNight) {}
