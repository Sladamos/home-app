package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.NextDue;
import java.time.LocalDate;

public record CompleteTaskCommand(CompletionKey key, LocalDate doneOn, NextDue next) {}
