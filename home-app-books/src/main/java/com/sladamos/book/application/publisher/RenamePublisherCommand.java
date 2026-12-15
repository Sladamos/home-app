package com.sladamos.book.application.publisher;

import com.sladamos.book.domain.details.Publisher;

public record RenamePublisherCommand(Publisher from, Publisher to) {}
