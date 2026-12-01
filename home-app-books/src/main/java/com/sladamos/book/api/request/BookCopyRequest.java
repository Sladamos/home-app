package com.sladamos.book.api.request;

import com.sladamos.book.domain.copy.CopyStatus;
import java.time.LocalDate;

public record BookCopyRequest(CopyStatus status, String person, LocalDate since) {}
