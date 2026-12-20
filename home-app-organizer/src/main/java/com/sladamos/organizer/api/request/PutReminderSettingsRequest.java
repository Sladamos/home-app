package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

@Schema(name = "PutOrganizerReminderSettingsRequest")
public record PutReminderSettingsRequest(
        LocalTime reminderHour, Boolean desktopNotices, QuietHoursRequest quietHours) {}
