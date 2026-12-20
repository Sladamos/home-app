package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

@Schema(name = "OrganizerQuietHoursRequest")
public record QuietHoursRequest(Boolean on, LocalTime from, LocalTime to) {}
