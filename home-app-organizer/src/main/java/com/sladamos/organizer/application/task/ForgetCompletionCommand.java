package com.sladamos.organizer.application.task;

public record ForgetCompletionCommand(CompletionKey key, boolean forgotten) {}
