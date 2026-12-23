package com.sladamos.architecture.samples.paths;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UnmappedController {

    @GetMapping("/books")
    public String books() {
        return "";
    }
}
