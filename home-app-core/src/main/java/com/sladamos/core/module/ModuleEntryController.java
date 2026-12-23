package com.sladamos.core.module;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ModuleEntryController {

    private final ModuleCatalogService moduleCatalogService;

    public ModuleEntryController(ModuleCatalogService moduleCatalogService) {
        this.moduleCatalogService = moduleCatalogService;
    }

    @GetMapping("/")
    public ResponseEntity<Void> openFirstModule() {
        return openInFirstModule("/");
    }

    @GetMapping("/settings")
    public ResponseEntity<Void> openSettings() {
        return openInFirstModule("/settings");
    }

    private ResponseEntity<Void> openInFirstModule(String page) {
        return moduleCatalogService
                .firstModule()
                .map(module -> URI.create(module.path() + page))
                .map(address -> ResponseEntity.status(HttpStatus.FOUND)
                        .location(address)
                        .<Void>build())
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
