package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InstanceRegistryTest {

    @TempDir
    private Path folder;

    @Test
    void onlyOneInstanceCanClaimTheFolderAtATime() {
        HomeAppFolder homeAppFolder = new HomeAppFolder(folder.resolve("HomeApp"));
        InstanceRegistry firstInstance = new InstanceRegistry(homeAppFolder);
        InstanceRegistry secondInstance = new InstanceRegistry(homeAppFolder);

        boolean firstClaimed = firstInstance.claim();
        boolean secondClaimed = secondInstance.claim();
        firstInstance.release();
        boolean claimedAfterRelease = secondInstance.claim();
        secondInstance.release();

        assertThat(firstClaimed).isTrue();
        assertThat(secondClaimed).isFalse();
        assertThat(claimedAfterRelease).isTrue();
    }

    @Test
    void remembersTheAddressOfTheRunningInstance() {
        InstanceRegistry instanceRegistry = new InstanceRegistry(new HomeAppFolder(folder));
        URI address = URI.create("http://localhost:52311/");

        boolean addressKnownBefore = instanceRegistry.runningAddress().isPresent();
        instanceRegistry.announce(address);

        assertThat(addressKnownBefore).isFalse();
        assertThat(instanceRegistry.runningAddress()).contains(address);
    }
}
