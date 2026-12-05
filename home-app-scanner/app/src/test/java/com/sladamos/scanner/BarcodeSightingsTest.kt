package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class BarcodeSightingsTest {

    private val isbn = "9788328708051"
    private var nowMillis = 1_000_000L
    private val barcodeSightings = BarcodeSightings { nowMillis }

    @Test
    fun treatsTheFirstSightingAsNew() {
        assertThat(barcodeSightings.isStillInView(isbn)).isFalse()
    }

    @Test
    fun ignoresABarcodeThatStaysInFrontOfTheCamera() {
        barcodeSightings.isStillInView(isbn)
        nowMillis += 2_000L
        barcodeSightings.isStillInView(isbn)
        nowMillis += 2_000L

        assertThat(barcodeSightings.isStillInView(isbn)).isTrue()
    }

    @Test
    fun letsTheSameBookBeScannedAgainAfterItWasTakenAway() {
        barcodeSightings.isStillInView(isbn)
        nowMillis += 5_000L

        assertThat(barcodeSightings.isStillInView(isbn)).isFalse()
    }

    @Test
    fun startsAfreshAfterForgetting() {
        barcodeSightings.isStillInView(isbn)
        barcodeSightings.forget()

        assertThat(barcodeSightings.isStillInView(isbn)).isFalse()
    }
}
