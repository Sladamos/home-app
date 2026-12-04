package com.sladamos.book.infrastructure.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TitleVolumesTest {

    private final TitleVolumes titleVolumes = new TitleVolumes(new VolumeNumbers());

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "Dziedzictwo (Tom I)|Dziedzictwo|1",
                "Dziedzictwo (Tom II)|Dziedzictwo|2",
                "Potop (t. 3)|Potop|3",
                "Dziedzictwo. Tom 1|Dziedzictwo|1",
                "Ziemia obiecana, t. II|Ziemia obiecana|2",
                "The Fellowship of the Ring (Vol. 1)|The Fellowship of the Ring|1"
            })
    void shouldTakeTheVolumeOutOfTheTitle(String fullTitle, String title, int volume) {
        assertThat(titleVolumes.split(fullTitle)).isEqualTo(new TitleWithVolume(title, volume));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Dziedzictwo",
                "Dziedzictwo : dziedzictwa księga czwarta",
                "Wujek Tom",
                "Opowieści (prawie) prawdziwe",
                "Rok 1984 (wydanie jubileuszowe)"
            })
    void shouldLeaveATitleWithoutAVolumeAsItIs(String fullTitle) {
        assertThat(titleVolumes.split(fullTitle)).isEqualTo(new TitleWithVolume(fullTitle, null));
    }
}
