package com.sladamos.organizer.application.phone;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(
        name = "OrganizerPhoneTaskView",
        requiredProperties = {"id", "text", "writtenAt"})
public record PhoneTaskView(UUID id, String text, LocalDateTime writtenAt) {}
