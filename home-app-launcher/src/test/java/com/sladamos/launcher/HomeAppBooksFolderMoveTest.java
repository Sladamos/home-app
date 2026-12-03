package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HomeAppBooksFolderMoveTest {

    @TempDir
    private Path localAppData;

    private Path homeApp;
    private Path homeAppBooks;
    private HomeAppBooksFolderMove homeAppBooksFolderMove;

    @BeforeEach
    void createFolders() throws IOException {
        homeApp = Files.createDirectories(localAppData.resolve("HomeApp"));
        homeAppBooks = localAppData.resolve("HomeAppBooks");
        homeAppBooksFolderMove = new HomeAppBooksFolderMove(new HomeAppFolder(homeApp));
    }

    private void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    @Test
    void movesTheLibraryCoversAndBackupsIntoHomeAppAndRemovesTheOldFolder() throws IOException {
        write(homeAppBooks.resolve("data/bookdb.mv.db"), "library");
        write(homeAppBooks.resolve("data/bookdb.trace.db"), "trace");
        write(homeAppBooks.resolve("images/covers/cover.jpg"), "cover");
        write(homeAppBooks.resolve("backup/books.zip"), "backup");

        homeAppBooksFolderMove.moveIntoHomeApp();

        assertThat(homeApp.resolve("data/library.mv.db")).hasContent("library");
        assertThat(homeApp.resolve("data/library.trace.db")).hasContent("trace");
        assertThat(homeApp.resolve("images/covers/cover.jpg")).hasContent("cover");
        assertThat(homeApp.resolve("backup/books.zip")).hasContent("backup");
        assertThat(homeAppBooks).doesNotExist();
    }

    @Test
    void keepsEverythingElseOfTheOldFolderAmongTheBackups() throws IOException {
        write(homeAppBooks.resolve("data/bookdb.mv.db"), "library");
        write(homeAppBooks.resolve("logs/books.log"), "old log");

        homeAppBooksFolderMove.moveIntoHomeApp();

        assertThat(homeApp.resolve("backup/HomeAppBooks-previous/logs/books.log"))
                .hasContent("old log");
        assertThat(homeAppBooks).doesNotExist();
    }

    @Test
    void neverReplacesALibraryThatIsAlreadyInHomeApp() throws IOException {
        write(homeApp.resolve("data/library.mv.db"), "current library");
        write(homeAppBooks.resolve("data/bookdb.mv.db"), "older library");

        homeAppBooksFolderMove.moveIntoHomeApp();

        assertThat(homeApp.resolve("data/library.mv.db")).hasContent("current library");
        assertThat(homeApp.resolve("backup/HomeAppBooks-previous/data/bookdb.mv.db"))
                .hasContent("older library");
    }

    @Test
    void leavesHomeAppAloneWhenThereIsNoOldFolder() throws IOException {
        write(homeApp.resolve("data/bookdb.mv.db"), "unrelated");

        homeAppBooksFolderMove.moveIntoHomeApp();

        assertThat(homeApp.resolve("data/bookdb.mv.db")).hasContent("unrelated");
        assertThat(homeApp.resolve("data/library.mv.db")).doesNotExist();
        assertThat(homeApp.resolve("backup")).doesNotExist();
    }
}
