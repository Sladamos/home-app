package com.sladamos.core.module.choice.api;

import com.sladamos.core.module.choice.application.ModuleChoiceService;
import com.sladamos.core.module.choice.application.ModuleChoiceView;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/module-choice")
@Tag(name = "Module choice")
public class ModuleChoiceController {

    private final ModuleChoiceService moduleChoiceService;

    public ModuleChoiceController(ModuleChoiceService moduleChoiceService) {
        this.moduleChoiceService = moduleChoiceService;
    }

    @GetMapping
    public ModuleChoiceView moduleChoice() {
        return moduleChoiceService.choice();
    }

    @PutMapping("/modules/{moduleId}")
    public ModuleChoiceView turnOnModule(@PathVariable String moduleId) {
        return moduleChoiceService.turnOn(moduleId);
    }

    @DeleteMapping("/modules/{moduleId}")
    public ModuleChoiceView turnOffModule(@PathVariable String moduleId) {
        return moduleChoiceService.turnOff(moduleId);
    }

    @PutMapping("/restart")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void restartHomeApp() {
        moduleChoiceService.restart();
    }
}
