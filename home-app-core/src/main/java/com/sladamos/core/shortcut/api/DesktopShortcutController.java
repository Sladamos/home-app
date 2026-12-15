package com.sladamos.core.shortcut.api;

import com.sladamos.core.shortcut.application.DesktopShortcutService;
import com.sladamos.core.shortcut.application.DesktopShortcutView;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/desktop-shortcut")
@Tag(name = "Desktop shortcut")
public class DesktopShortcutController {

    private final DesktopShortcutService desktopShortcutService;

    public DesktopShortcutController(DesktopShortcutService desktopShortcutService) {
        this.desktopShortcutService = desktopShortcutService;
    }

    @GetMapping
    public DesktopShortcutView desktopShortcut() {
        return desktopShortcutService.shortcut();
    }

    @PutMapping
    public DesktopShortcutView putDesktopShortcut() {
        return desktopShortcutService.put();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDesktopShortcut() {
        desktopShortcutService.remove();
    }
}
