package com.sladamos.core.module;

import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/modules")
@Tag(name = "Modules")
public class ModuleController {

    private final ModuleCatalog moduleCatalog;

    public ModuleController(ModuleCatalog moduleCatalog) {
        this.moduleCatalog = moduleCatalog;
    }

    @GetMapping
    public List<ModuleView> installedModules() {
        return moduleCatalog.installedModules().stream()
                .map(module -> new ModuleView(
                        module.id(),
                        module.path(),
                        module.look().icon(),
                        module.look().accent(),
                        module.names()))
                .toList();
    }
}
