package com.sladamos.book.application.query;

import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.LocalDate;

public record ReadingView(ReadingStatus status, LocalDate finishedOn) {}
