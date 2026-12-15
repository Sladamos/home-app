package com.sladamos.core.shortcut.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class DesktopShortcutUnavailableException extends RuntimeException {

    public DesktopShortcutUnavailableException() {
        super("A desktop shortcut needs HomeApp installed on Windows");
    }
}
