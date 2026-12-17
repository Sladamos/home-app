package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.task.MoveScope;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;

@Schema(name = "PutOrganizerTaskDueRequest")
public record PutTaskDueRequest(LocalDate date, LocalTime time, MoveScope scope) {}
