package com.sladamos.organizer.application.task;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;

@Schema(
        name = "OrganizerDueView",
        requiredProperties = {"date"})
public record DueView(LocalDate date, LocalTime time) {}
