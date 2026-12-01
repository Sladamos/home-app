package com.sladamos.book.api.request;

import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.LocalDate;

public record BookReadingRequest(ReadingStatus status, LocalDate finishedOn) {}
