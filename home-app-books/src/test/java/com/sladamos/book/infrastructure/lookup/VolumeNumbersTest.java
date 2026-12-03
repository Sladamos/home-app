package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VolumeNumbersTest {

    private final VolumeNumbers volumeNumbers = new VolumeNumbers();

    @Test
    void shouldReadTheVolumeNumberWrittenInManyWays() {
        assertThat(volumeNumbers.volumeOf("T. 1 /")).contains(1);
        assertThat(volumeNumbers.volumeOf("Tom 12.")).contains(12);
        assertThat(volumeNumbers.volumeOf("Cz. 2 :")).contains(2);
        assertThat(volumeNumbers.volumeOf("t. II")).contains(2);
        assertThat(volumeNumbers.volumeOf("T. IV,")).contains(4);
        assertThat(volumeNumbers.volumeOf("Vol. 3")).contains(3);
        assertThat(volumeNumbers.volumeOf("3.")).contains(3);
    }

    @Test
    void shouldNotTakeAPartNameForAVolume() {
        assertThat(volumeNumbers.volumeOf("Wiosna")).isEmpty();
        assertThat(volumeNumbers.volumeOf("Tytus i Romek")).isEmpty();
    }
}
