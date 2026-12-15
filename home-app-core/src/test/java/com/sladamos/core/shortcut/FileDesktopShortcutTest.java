package com.sladamos.core.shortcut;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.core.shortcut.infrastructure.FileDesktopShortcut;
import com.sladamos.core.shortcut.infrastructure.ShortcutPlace;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileDesktopShortcutTest {

    private static final Path APPLICATION = Path.of("C:/Program Files/HomeApp/HomeApp.exe");

    @TempDir
    private Path desktop;

    private final RecordedShortcutWriter recordedShortcutWriter = new RecordedShortcutWriter();

    @Test
    void putsTheShortcutOnTheDesktopOnlyWhenAsked() {
        FileDesktopShortcut fileDesktopShortcut = shortcut();
        assertThat(fileDesktopShortcut.onDesktop()).isFalse();

        fileDesktopShortcut.put();

        assertThat(fileDesktopShortcut.onDesktop()).isTrue();
        assertThat(recordedShortcutWriter.written).containsExactly(desktop.resolve("HomeApp.lnk"));
        assertThat(recordedShortcutWriter.application).isEqualTo(APPLICATION);
    }

    @Test
    void leavesAShortcutAlreadyOnTheDesktopAlone() throws IOException {
        Files.writeString(desktop.resolve("HomeApp.lnk"), "made by the owner");

        shortcut().put();

        assertThat(recordedShortcutWriter.written).isEmpty();
        assertThat(Files.readString(desktop.resolve("HomeApp.lnk"))).isEqualTo("made by the owner");
    }

    @Test
    void removesOnlyItsOwnShortcut() throws IOException {
        Files.writeString(desktop.resolve("HomeApp.lnk"), "shortcut");
        Files.writeString(desktop.resolve("Notes.lnk"), "other");
        FileDesktopShortcut fileDesktopShortcut = shortcut();

        fileDesktopShortcut.remove();
        fileDesktopShortcut.remove();

        assertThat(fileDesktopShortcut.onDesktop()).isFalse();
        assertThat(desktop.resolve("Notes.lnk")).exists();
    }

    private FileDesktopShortcut shortcut() {
        ShortcutPlace shortcutPlace = new ShortcutPlace(() -> desktop, "HomeApp");
        return new FileDesktopShortcut(shortcutPlace, APPLICATION, recordedShortcutWriter);
    }
}
