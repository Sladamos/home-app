package com.sladamos.book.application.lookup;

import java.time.Instant;
import java.util.concurrent.Future;

public record PendingResult<T>(Future<T> future, Instant deadline) {}
