package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.task.NextDueChoice;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutOrganizerCompletionRequest")
public record PutCompletionRequest(LocalDate doneOn, NextDueChoice next, DueRequest nextDue) {}
