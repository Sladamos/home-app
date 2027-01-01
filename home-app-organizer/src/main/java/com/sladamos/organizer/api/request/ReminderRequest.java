package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.task.PeriodUnit;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OrganizerReminderRequest")
public record ReminderRequest(
        Integer beforeCount,
        PeriodUnit beforeUnit,
        Integer beforeMinutes,
        Integer repeatEveryDays,
        Integer repeatEveryMinutes,
        Boolean important) {}
