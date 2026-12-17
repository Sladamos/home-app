package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;

@Schema(name = "OrganizerDueRequest")
public record DueRequest(LocalDate date, LocalTime time) {}
