package com.sladamos.launcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrashReports {

    private static final Logger LOGGER = LoggerFactory.getLogger(CrashReports.class);

    private static final String REPORT_PREFIX = "hs_err_pid";
    private static final String REPORT_SUFFIX = ".log";
    private static final String HOME_APP_MARK = "com.sladamos";

    private final List<Path> searchedFolders;
    private final Path keptFolder;

    public CrashReports(List<Path> searchedFolders, Path keptFolder) {
        this.searchedFolders = searchedFolders;
        this.keptFolder = keptFolder;
    }

    public List<CrashReport> collect() {
        return searchedFolders.stream()
                .filter(Files::isDirectory)
                .distinct()
                .flatMap(this::reportsIn)
                .flatMap(this::read)
                .filter(report -> report.content().contains(HOME_APP_MARK))
                .map(this::keep)
                .toList();
    }

    private Stream<Path> reportsIn(Path folder) {
        try (Stream<Path> files = Files.list(folder)) {
            List<Path> reports = files.filter(this::isReport).toList();
            return reports.stream();
        } catch (IOException exception) {
            LOGGER.warn("Could not look for crash reports in {}", folder, exception);
            return Stream.empty();
        }
    }

    private boolean isReport(Path file) {
        String name = file.getFileName().toString();
        return name.startsWith(REPORT_PREFIX) && name.endsWith(REPORT_SUFFIX) && Files.isRegularFile(file);
    }

    private Stream<CrashReport> read(Path report) {
        try {
            String content = Files.readString(report, StandardCharsets.ISO_8859_1);
            return Stream.of(new CrashReport(report.toString(), content));
        } catch (IOException exception) {
            LOGGER.warn("Could not read the crash report {}", report, exception);
            return Stream.empty();
        }
    }

    private CrashReport keep(CrashReport report) {
        try {
            Path found = Path.of(report.name());
            Files.createDirectories(keptFolder);
            Path kept = keptFolder.resolve(found.getFileName());
            Files.move(found, kept, StandardCopyOption.REPLACE_EXISTING);
            return new CrashReport(kept.toString(), report.content());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
