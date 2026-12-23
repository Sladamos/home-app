package com.sladamos.architecture.samples.layers.api;

import com.sladamos.architecture.samples.layers.infrastructure.ShelfRepository;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShelfRepositoryController {

    private final ShelfRepository shelfRepository;

    public ShelfRepositoryController(ShelfRepository shelfRepository) {
        this.shelfRepository = shelfRepository;
    }

    public long shelves() {
        return shelfRepository.count();
    }
}
