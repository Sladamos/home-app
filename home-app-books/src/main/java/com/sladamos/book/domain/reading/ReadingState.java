package com.sladamos.book.domain.reading;

import java.util.Optional;

public interface ReadingState {

    ReadingStatus status();

    Optional<ReadDate> finishedOn();

    ReadingState start();

    ReadingState finish(ReadDate date);

    ReadingState reset();
}
