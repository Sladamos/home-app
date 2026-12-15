package com.sladamos.book.api;

import com.sladamos.book.api.request.RenamePublisherRequest;
import com.sladamos.book.application.publisher.RenamePublisherCommand;
import com.sladamos.book.domain.details.Publisher;
import org.springframework.stereotype.Component;

@Component
public class PublisherRequestMapper {

    public RenamePublisherCommand renamePublisherCommand(RenamePublisherRequest request) {
        Publisher from = new Publisher(request.from());
        Publisher to = new Publisher(request.to());
        return new RenamePublisherCommand(from, to);
    }
}
