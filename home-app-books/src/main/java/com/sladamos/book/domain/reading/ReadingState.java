package com.sladamos.book.domain.reading;

import java.util.Optional;

public sealed interface ReadingState permits NotRead, ReadingInProgress, ReadingFinished {

    ReadingStatus status();

    Optional<ReadDate> finishedOn();

    ReadingState start();

    ReadingState finish(ReadDate date);

    ReadingState reset();
}
