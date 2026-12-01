package com.sladamos.book.api.request;

import java.time.LocalDate;

public record PersonOnDateRequest(String person, LocalDate date) {}
