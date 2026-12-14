package com.sladamos.scanner.connection

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PhoneKeysTest {

    private val phoneKeys = PhoneKeys()

    @Test
    fun hashesAKeyTheWayTheDatabaseDoes() {
        assertThat(phoneKeys.hashOf("abc"))
            .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
    }

    @Test
    fun makesALongKeyThatIsDifferentEveryTime() {
        val phoneKey = phoneKeys.newKey()

        assertThat(phoneKey).hasSize(43)
        assertThat(phoneKeys.newKey()).isNotEqualTo(phoneKey)
    }
}
