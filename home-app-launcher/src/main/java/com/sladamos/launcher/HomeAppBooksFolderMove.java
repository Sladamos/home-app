package com.sladamos.launcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;

public class HomeAppBooksFolderMove implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private static final Logger log = LoggerFactory.getLogger(HomeAppBooksFolderMove.class);
    private static final String PREVIOUS_FOLDER = "HomeAppBooks";
    private static final String LEFTOVERS_FOLDER = "HomeAppBooks-previous";

    private final HomeAppFolder homeAppFolder;

    public HomeAppBooksFolderMove(HomeAppFolder homeAppFolder) {
        this.homeAppFolder = homeAppFolder;
    }

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        moveIntoHomeApp();
    }

    public void moveIntoHomeApp() {
        Path previousFolder = homeAppFolder.path().resolveSibling(PREVIOUS_FOLDER);
        if (!Files.isDirectory(previousFolder)) {
            return;
        }
        log.info("Moving {} into {}", previousFolder, homeAppFolder.path());
        movesFrom(previousFolder).forEach(this::move);
        keepLeftovers(previousFolder);
    }

    private List<FolderMove> movesFrom(Path previousFolder) {
        Path data = homeAppFolder.path().resolve("data");
        return List.of(
                new FolderMove(previousFolder.resolve("data/bookdb.mv.db"), data.resolve("library.mv.db")),
                new FolderMove(previousFolder.resolve("data/bookdb.trace.db"), data.resolve("library.trace.db")),
                new FolderMove(
                        previousFolder.resolve("images"), homeAppFolder.path().resolve("images")),
                new FolderMove(
                        previousFolder.resolve("backup"), homeAppFolder.path().resolve("backup")));
    }

    private void move(FolderMove folderMove) {
        if (!Files.exists(folderMove.from()) || Files.exists(folderMove.to())) {
            return;
        }
        try {
            Files.createDirectories(folderMove.to().getParent());
            Files.move(folderMove.from(), folderMove.to());
            log.info("Moved {} to {}", folderMove.from(), folderMove.to());
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not move " + folderMove.from() + " to " + folderMove.to(), exception);
        }
    }

    private void keepLeftovers(Path previousFolder) {
        Path leftovers = homeAppFolder.path().resolve("backup").resolve(LEFTOVERS_FOLDER);
        try {
            if (isEmpty(previousFolder)) {
                Files.delete(previousFolder);
                return;
            }
            if (Files.exists(leftovers)) {
                log.warn("{} already exists; {} stays where it is", leftovers, previousFolder);
                return;
            }
            Files.createDirectories(leftovers.getParent());
            Files.move(previousFolder, leftovers);
            log.info("Kept the rest of {} in {}", previousFolder, leftovers);
        } catch (IOException exception) {
            log.warn("Could not tidy up {}; it stays where it is", previousFolder, exception);
        }
    }

    private boolean isEmpty(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.findAny().isEmpty();
        }
    }
}
