package com.sladamos.book.api;

import com.sladamos.book.api.request.RenamePublisherRequest;
import com.sladamos.book.application.publisher.PublisherService;
import com.sladamos.book.application.publisher.PublisherView;
import com.sladamos.book.application.publisher.RenamePublisherCommand;
import com.sladamos.book.application.shelf.BookShelfService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/publishers", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book publishers")
public class PublisherController {

    private final BookShelfService bookShelfService;
    private final PublisherService publisherService;
    private final PublisherRequestMapper publisherRequestMapper;

    public PublisherController(
            BookShelfService bookShelfService,
            PublisherService publisherService,
            PublisherRequestMapper publisherRequestMapper) {
        this.bookShelfService = bookShelfService;
        this.publisherService = publisherService;
        this.publisherRequestMapper = publisherRequestMapper;
    }

    @GetMapping
    public List<String> publishers() {
        return bookShelfService.publishers();
    }

    @GetMapping("/usage")
    public List<PublisherView> publisherUsage() {
        return publisherService.usage();
    }

    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description =
                    "Every book with exactly this publisher gets the new name; repeating the call changes" + " nothing")
    public void renamePublisher(@RequestBody RenamePublisherRequest request) {
        RenamePublisherCommand command = publisherRequestMapper.renamePublisherCommand(request);
        publisherService.rename(command);
    }
}
