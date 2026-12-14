package com.sladamos.scanner

import com.sladamos.scanner.connection.PhoneConnection
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CoverStartTest {

    private val coverStart = CoverStart()

    private val phoneConnection = PhoneConnection("https://relay", "key", "phone", "secret")
    private val bookSession = ScanSession(phoneConnection, "session", "Diuna")
    private val scanSession = ScanSession(phoneConnection, "session")

    @Test
    fun opensTheCameraAtOnceWhenTheComputerAsksForACover() {
        assertThat(coverStart.afterOpening(bookSession)?.isbn).isNull()
        assertThat(coverStart.afterOpening(bookSession)).isNotNull()
    }

    @Test
    fun waitsForBarcodesWhenTheComputerScansBooks() {
        assertThat(coverStart.afterOpening(scanSession)).isNull()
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
