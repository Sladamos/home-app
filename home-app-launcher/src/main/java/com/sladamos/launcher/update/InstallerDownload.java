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
import java.util.HexFormat;

public class InstallerDownload {

    private static final String USER_AGENT = "HomeApp-updater";
    private static final String PARTIAL = ".part";
    private static final int BUFFER_SIZE = 64 * 1024;
    private static final int OK = 200;
    private static final int ALL = 100;

    private final HttpClient httpClient;
    private final Path updatesFolder;

    public InstallerDownload(HttpClient httpClient, Path updatesFolder) {
        this.httpClient = httpClient;
        this.updatesFolder = updatesFolder;
    }

    public Path download(ReleaseInstaller installer, DownloadProgress downloadProgress) {
        Path target = updatesFolder.resolve(installer.name());
        Path partial = updatesFolder.resolve(installer.name() + PARTIAL);
        try {
            Files.createDirectories(updatesFolder);
            InputStream body = bodyOf(installer);
            InstallerTransfer transfer = new InstallerTransfer(body, installer, partial);
            String sha256 = saved(transfer, downloadProgress);
            if (!sha256.equalsIgnoreCase(installer.sha256())) {
                Files.deleteIfExists(partial);
                throw new UpdateFailedException("The downloaded " + installer.name() + " is not the published one");
            }
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not download " + installer.download(), exception);
        }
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

    private record InstallerTransfer(InputStream body, ReleaseInstaller installer, Path file) {}
}
