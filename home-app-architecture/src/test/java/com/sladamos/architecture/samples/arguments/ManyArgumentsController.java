package com.sladamos.architecture.samples.arguments;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

public class ManyArgumentsController {

    @GetMapping
    public String found(@RequestParam String first, @RequestParam String second, @RequestParam String third) {
        return first + second + third;
    }
}
