package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PairingCodeReaderTest {

    private val pairingCodeReader = PairingCodeReader()
    private val sessionId = "3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60"

    @Test
    fun readsThePairingCodeShownByHomeApp() {
        val text = "homeapp-scan:1?url=https%3A%2F%2Fabc.supabase.co%2F&key=sb_publishable_x&session=$sessionId&secret=s3cr3t"

        val pairingCode = pairingCodeReader.read(text)

        assertThat(pairingCode).isEqualTo(PairingCode("https://abc.supabase.co", "sb_publishable_x", sessionId, "s3cr3t"))
    }

    @Test
    fun readsTheTitleOfTheBookWhoseCoverTheComputerWaitsFor() {
        val text = "homeapp-scan:1?url=https%3A%2F%2Fabc.supabase.co&key=k&session=$sessionId&secret=s" +
            "&cover=Ogniem+i+mieczem"

        assertThat(pairingCodeReader.read(text)?.coverFor).isEqualTo("Ogniem i mieczem")
    }

    @Test
    fun ignoresOtherQrCodes() {
        assertThat(pairingCodeReader.read("https://example.com")).isNull()
    }

    @Test
    fun refusesAProjectWithoutHttps() {
        val text = "homeapp-scan:1?url=http%3A%2F%2Fabc.supabase.co&key=k&session=$sessionId&secret=s"

        assertThat(pairingCodeReader.read(text)).isNull()
    }

    @Test
    fun refusesACodeWithoutASecret() {
        val text = "homeapp-scan:1?url=https%3A%2F%2Fabc.supabase.co&key=k&session=$sessionId"

        assertThat(pairingCodeReader.read(text)).isNull()
    }

    @Test
    fun refusesASessionThatIsNotAnIdentifier() {
        val text = "homeapp-scan:1?url=https%3A%2F%2Fabc.supabase.co&key=k&session=1&secret=s"

        assertThat(pairingCodeReader.read(text)).isNull()
    }
}
