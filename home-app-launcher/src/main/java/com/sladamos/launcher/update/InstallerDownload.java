package com.sladamos.launcher.update;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InstallerDownload {

    private static final String USER_AGENT = "HomeApp-updater";
    private static final String PARTIAL = ".part";
    private static final int BUFFER_SIZE = 64 * 1024;
    private static final int OK = 200;
    private static final int ALL = 100;

    private static final Logger log = LoggerFactory.getLogger(InstallerDownload.class);
    private static final Pattern INSTALLER_NAME = Pattern.compile("^HomeApp-(.+)\\.msi$");

    private final HttpClient httpClient;
    private final Path updatesFolder;
    private final AppVersionReader appVersionReader = new AppVersionReader();

    public InstallerDownload(HttpClient httpClient, Path updatesFolder) {
        this.httpClient = httpClient;
        this.updatesFolder = updatesFolder;
    }

    public Path download(ReleaseInstaller installer, DownloadProgress downloadProgress) {
        Path target = updatesFolder.resolve(installer.name());
        Path partial = updatesFolder.resolve(installer.name() + PARTIAL);
        try {
            if (isAlreadyDownloaded(installer, target)) {
                downloadProgress.downloaded(ALL);
                return target;
            }
            Files.createDirectories(updatesFolder);
            PendingDownload pendingDownload = new PendingDownload(installer, partial);
            savePublished(pendingDownload, downloadProgress);
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException exception) {
            deletePartial(partial);
            throw new UpdateFailedException("Could not download " + installer.download(), exception);
        } catch (RuntimeException exception) {
            deletePartial(partial);
            throw exception;
        }
    }

    public void removeInstallersOtherThan(AppVersion runningVersion) {
        List<Path> files = filesInUpdatesFolder();
        List<Path> unfinished =
                files.stream().filter(file -> nameOf(file).endsWith(PARTIAL)).toList();
        List<SavedInstaller> installers = installersAmong(files);
        List<Path> outdated = installers.stream()
                .filter(installer -> !installer.version().equals(runningVersion))
                .map(SavedInstaller::file)
                .toList();
        try {
            for (Path file :
                    Stream.concat(unfinished.stream(), outdated.stream()).toList()) {
                Files.deleteIfExists(file);
            }
        } catch (IOException exception) {
            log.warn("Could not remove the old installers from {}", updatesFolder, exception);
        }
    }

    public Optional<SavedInstaller> installerBefore(AppVersion installedVersion) {
        List<Path> files = filesInUpdatesFolder();
        return installersAmong(files).stream()
                .filter(installer -> installedVersion.isNewerThan(installer.version()))
                .findFirst();
    }

    public Optional<Path> installerOf(AppVersion version) {
        List<Path> files = filesInUpdatesFolder();
        return installersAmong(files).stream()
                .filter(installer -> installer.version().equals(version))
                .map(SavedInstaller::file)
                .findFirst();
    }

    private List<Path> filesInUpdatesFolder() {
        if (!Files.isDirectory(updatesFolder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(updatesFolder)) {
            return files.toList();
        } catch (IOException exception) {
            log.warn("Could not look into {}", updatesFolder, exception);
            return List.of();
        }
    }

    private List<SavedInstaller> installersAmong(List<Path> files) {
        return files.stream()
                .flatMap(file -> savedInstaller(file).stream())
                .sorted(Comparator.comparing(SavedInstaller::version).reversed())
                .toList();
    }

    private Optional<SavedInstaller> savedInstaller(Path file) {
        Matcher installerName = INSTALLER_NAME.matcher(nameOf(file));
        if (!installerName.matches()) {
            return Optional.empty();
        }
        Optional<AppVersion> version = appVersionReader.read(installerName.group(1));
        return version.map(found -> new SavedInstaller(found, file));
    }

    private String nameOf(Path file) {
        return file.getFileName().toString();
    }

    private boolean isAlreadyDownloaded(ReleaseInstaller installer, Path target) throws IOException {
        if (!Files.isRegularFile(target)) {
            return false;
        }
        String sha256 = sha256Of(target);
        return sha256.equalsIgnoreCase(installer.sha256());
    }

    private void savePublished(PendingDownload pendingDownload, DownloadProgress downloadProgress)
            throws IOException {
        ReleaseInstaller installer = pendingDownload.installer();
        InputStream body = bodyOf(installer);
        InstallerTransfer transfer = new InstallerTransfer(body, installer, pendingDownload.partial());
        String sha256 = saved(transfer, downloadProgress);
        if (!sha256.equalsIgnoreCase(installer.sha256())) {
            throw new UpdateFailedException("The downloaded " + installer.name() + " is not the published one");
        }
    }

    private void deletePartial(Path partial) {
        try {
            Files.deleteIfExists(partial);
        } catch (IOException exception) {
            log.warn("Could not delete the unfinished download {}", partial, exception);
        }
    }

    private String sha256Of(Path file) throws IOException {
        MessageDigest digest = sha256();
        byte[] buffer = new byte[BUFFER_SIZE];
        try (InputStream input = Files.newInputStream(file)) {
            int read = input.read(buffer);
            while (read >= 0) {
                digest.update(buffer, 0, read);
                read = input.read(buffer);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private InputStream bodyOf(ReleaseInstaller installer) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(installer.download())
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != OK) {
                response.body().close();
                throw new UpdateFailedException("The installer answered " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new UpdateFailedException("Downloading the installer was interrupted", exception);
        }
    }

    private String saved(InstallerTransfer transfer, DownloadProgress downloadProgress) throws IOException {
        MessageDigest digest = sha256();
        byte[] buffer = new byte[BUFFER_SIZE];
        long downloaded = 0;
        try (InputStream input = transfer.body();
                OutputStream output = Files.newOutputStream(transfer.file())) {
            int read = input.read(buffer);
            while (read >= 0) {
                output.write(buffer, 0, read);
                digest.update(buffer, 0, read);
                downloaded += read;
                downloadProgress.downloaded(percentOf(downloaded, transfer.installer()));
                read = input.read(buffer);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private int percentOf(long downloaded, ReleaseInstaller installer) {
        if (installer.size() <= 0) {
            return 0;
        }
        long percent = downloaded * ALL / installer.size();
        return (int) Math.min(percent, ALL);
    }

    private MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Java always knows SHA-256", exception);
        }
    }

    private record PendingDownload(ReleaseInstaller installer, Path partial) {}

    private record InstallerTransfer(InputStream body, ReleaseInstaller installer, Path file) {}
}
