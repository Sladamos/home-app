package com.sladamos.book.application.lookup;

public record WaitFallback<T>(String what, T value) {}
