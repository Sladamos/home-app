package com.sladamos.launcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

public class InstanceRegistry {

    private final HomeAppFolder homeAppFolder;
    private FileChannel lockChannel;

    public InstanceRegistry(HomeAppFolder homeAppFolder) {
        this.homeAppFolder = homeAppFolder;
    }

    public boolean claim() {
        try {
            Files.createDirectories(homeAppFolder.path());
            FileChannel channel =
                    FileChannel.open(homeAppFolder.lockFile(), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            return holdLock(channel);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public void announce(URI address) {
        try {
            Files.writeString(homeAppFolder.addressFile(), address.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public Optional<URI> runningAddress() {
        if (Files.notExists(homeAppFolder.addressFile())) {
            return Optional.empty();
        }
        try {
            String address = Files.readString(homeAppFolder.addressFile(), StandardCharsets.UTF_8);
            return Optional.of(URI.create(address.strip()));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public void release() {
        if (lockChannel == null) {
            return;
        }
        try {
            lockChannel.close();
            lockChannel = null;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private boolean holdLock(FileChannel channel) throws IOException {
        Optional<FileLock> lock = tryLock(channel);
        if (lock.isEmpty()) {
            channel.close();
            return false;
        }
        lockChannel = channel;
        Runtime.getRuntime().addShutdownHook(new Thread(this::release, "instance-release"));
        return true;
    }

    private Optional<FileLock> tryLock(FileChannel channel) throws IOException {
        try {
            FileLock lock = channel.tryLock();
            return Optional.ofNullable(lock);
        } catch (OverlappingFileLockException lockedInThisProcess) {
            return Optional.empty();
        }
    }
}
