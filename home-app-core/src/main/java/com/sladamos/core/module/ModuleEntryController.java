package com.sladamos.core.module;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ModuleEntryController {

    private final ModuleCatalog moduleCatalog;

    public ModuleEntryController(ModuleCatalog moduleCatalog) {
        this.moduleCatalog = moduleCatalog;
    }

    @GetMapping("/")
    public ResponseEntity<Void> openFirstModule() {
        return moduleCatalog
                .firstModule()
                .map(module -> URI.create(module.path() + "/"))
                .map(address -> ResponseEntity.status(HttpStatus.FOUND)
                        .location(address)
                        .<Void>build())
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
