package com.sladamos.scanner.connection

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PhonePairingCodeReaderTest {

    private val phonePairingCodeReader = PhonePairingCodeReader()
    private val pairingId = "3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60"

    @Test
    fun readsTheCodeShownByHomeApp() {
        val text = "homeapp-phone:1?url=https%3A%2F%2Fabc.supabase.co%2F&key=k&pairing=$pairingId&secret=s3cr3t"

        assertThat(phonePairingCodeReader.read(text))
            .isEqualTo(PhonePairingCode("https://abc.supabase.co", "k", pairingId, "s3cr3t"))
    }

    @Test
    fun ignoresOtherAndIncompleteCodes() {
        val address = "url=https%3A%2F%2Fabc.supabase.co&key=k"

        assertThat(phonePairingCodeReader.read("https://example.com")).isNull()
        assertThat(phonePairingCodeReader.read("homeapp-phone:1?$address&pairing=$pairingId")).isNull()
        assertThat(phonePairingCodeReader.read("homeapp-phone:1?$address&pairing=1&secret=s")).isNull()
        assertThat(phonePairingCodeReader.read("homeapp-phone:1?url=%&key=k&pairing=$pairingId&secret=s")).isNull()
    }

    @Test
    fun refusesAProjectWithoutHttps() {
        val text = "homeapp-phone:1?url=http%3A%2F%2Fabc.supabase.co&key=k&pairing=$pairingId&secret=s"

        assertThat(phonePairingCodeReader.read(text)).isNull()
    }

    @Test
    fun recognisesACodeOfAnOlderHomeApp() {
        assertThat(phonePairingCodeReader.isFromOlderHomeApp("homeapp-scan:1?url=x")).isTrue()
        assertThat(phonePairingCodeReader.isFromOlderHomeApp("homeapp-phone:1?url=x")).isFalse()
    }
}
