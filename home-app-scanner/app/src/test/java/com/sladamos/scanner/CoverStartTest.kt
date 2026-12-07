package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CoverStartTest {

    private val coverStart = CoverStart()

    private val bookPairing = PairingCode("https://relay", "key", "session", "secret", "Diuna")
    private val scanPairing = PairingCode("https://relay", "key", "session", "secret")

    @Test
    fun opensTheCameraAtOnceWhenTheComputerAsksForACover() {
        assertThat(coverStart.afterPairing(bookPairing)?.isbn).isNull()
        assertThat(coverStart.afterPairing(bookPairing)).isNotNull()
    }

    @Test
    fun waitsForBarcodesWhenPairedForScanning() {
        assertThat(coverStart.afterPairing(scanPairing)).isNull()
    }

    @Test
    fun opensTheCameraForTheScannedBookWhenCoversAreScannedToo() {
        assertThat(coverStart.afterScan("9788375780635", true)?.isbn).isEqualTo("9788375780635")
    }

    @Test
    fun keepsScanningWhenCoversAreNotScanned() {
        assertThat(coverStart.afterScan("9788375780635", false)).isNull()
    }
}
