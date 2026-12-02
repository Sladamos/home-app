package com.sladamos;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URL;
import org.junit.jupiter.api.Test;

class CloudCredentialsPackagingTest {

    @Test
    void shouldKeepCloudCredentialsOutOfTheApplication() {
        URL cloudProfile = getClass().getResource("/application-cloud-eu.properties");

        assertThat(cloudProfile).isNull();
    }
}
