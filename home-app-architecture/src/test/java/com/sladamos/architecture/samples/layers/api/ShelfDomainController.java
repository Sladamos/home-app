package com.sladamos.architecture.samples.layers.api;

import com.sladamos.architecture.samples.layers.domain.Shelf;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShelfDomainController {

    public String nameOf(Shelf shelf) {
        return shelf.name();
    }
}
