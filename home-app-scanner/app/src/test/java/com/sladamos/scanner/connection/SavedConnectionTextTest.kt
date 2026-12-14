package com.sladamos.scanner.connection

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SavedConnectionTextTest {

    private val savedConnectionText = SavedConnectionText()
    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")

    @Test
    fun readsBackWhatItWrote() {
        val connected = SavedConnection(phoneConnection, null)
        val waiting = SavedConnection(phoneConnection, "4821")

        assertThat(savedConnectionText.read(savedConnectionText.textOf(connected))).isEqualTo(connected)
        assertThat(savedConnectionText.read(savedConnectionText.textOf(waiting))).isEqualTo(waiting)
    }

    @Test
    fun treatsADamagedTextAsNoConnection() {
        assertThat(savedConnectionText.read("{\"url\":\"https://abc\"}")).isNull()
        assertThat(savedConnectionText.read("oops")).isNull()
    }
}
