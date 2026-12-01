package com.sladamos.book.application.query;

import com.sladamos.book.domain.copy.CopyStatus;
import java.time.LocalDate;

public record CopyView(CopyStatus status, String person, LocalDate since) {}
