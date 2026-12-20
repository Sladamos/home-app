package com.sladamos.organizer.application.reminder;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

@Schema(
        name = "OrganizerQuietHoursView",
        requiredProperties = {"on", "from", "to"})
public record QuietHoursView(boolean on, LocalTime from, LocalTime to) {}
