package com.sladamos.architecture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The previous release keeps working on a database the new one migrated, so a migration only adds. Removing a
 * column or table goes in two releases: first stop using it, then remove it (expand and contract).
 */
public record SafeMigrations(Path folder, Set<String> releasedBefore) {

    private static final Pattern COMMENT = Pattern.compile("--[^\\n]*|/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern REMOVAL = Pattern.compile(
            "\\bdrop\\s+(column|table)\\b|\\brename\\s+(column\\b|to\\b)", Pattern.CASE_INSENSITIVE);

    public List<String> unsafe() {
        List<String> files = migrationFiles();
        Stream<String> removing = files.stream()
                .filter(file -> !releasedBefore.contains(file))
                .filter(this::removesSomething);
        Stream<String> missing = releasedBefore.stream()
                .filter(file -> !files.contains(file))
                .map(file -> file + " is allowed but missing");
        return Stream.concat(removing, missing).sorted().toList();
    }

    private List<String> migrationFiles() {
        try (Stream<Path> paths = Files.walk(folder)) {
            return paths.filter(path -> path.toString().endsWith(".sql"))
                    .map(path -> folder.relativize(path).toString().replace('\\', '/'))
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the migrations in " + folder, exception);
        }
    }

    private boolean removesSomething(String file) {
        try {
            String sql = Files.readString(folder.resolve(file));
            String withoutComments = COMMENT.matcher(sql).replaceAll(" ");
            return REMOVAL.matcher(withoutComments).find();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + file, exception);
        }
    }
}
