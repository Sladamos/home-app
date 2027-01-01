package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.PeriodUnit;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "OrganizerReminderView",
        requiredProperties = {"beforeCount", "beforeUnit", "important"})
public record ReminderView(
        int beforeCount,
        PeriodUnit beforeUnit,
        Integer beforeMinutes,
        Integer repeatEveryDays,
        Integer repeatEveryMinutes,
        boolean important) {}
