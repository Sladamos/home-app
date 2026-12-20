package com.sladamos.organizer.application.reminder;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

@Schema(
        name = "OrganizerReminderSettingsView",
        requiredProperties = {"reminderHour", "desktopNotices", "quietHours"})
public record ReminderSettingsView(LocalTime reminderHour, boolean desktopNotices, QuietHoursView quietHours) {}
