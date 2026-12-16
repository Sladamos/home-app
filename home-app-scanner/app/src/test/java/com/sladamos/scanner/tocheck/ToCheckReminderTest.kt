package com.sladamos.scanner.tocheck

import com.sladamos.scanner.AppModule
import com.sladamos.scanner.connection.PhoneConnection
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ToCheckReminderTest {

    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")
    private val longWaitingRelay = PlayedLongWaitingRelay()
    private val toCheckReminder = ToCheckReminder(longWaitingRelay)

    @Test
    fun collectsWhatWaitsLongInEveryShownModule() {
        longWaitingRelay.finance = FinanceLongWaiting(2, 1)
        longWaitingRelay.books = 3

        val longWaiting = toCheckReminder.longWaiting(phoneConnection, listOf(AppModule.BOOKS, AppModule.FINANCE))

        assertThat(longWaiting).isEqualTo(LongWaiting(2, 1, 3))
        assertThat(longWaiting.isEmpty()).isFalse()
    }

    @Test
    fun asksOnlyAboutTheModulesShownOnThePhone() {
        longWaitingRelay.finance = FinanceLongWaiting(2, 1)
        longWaitingRelay.books = 3

        val longWaiting = toCheckReminder.longWaiting(phoneConnection, listOf(AppModule.BOOKS))

        assertThat(longWaiting).isEqualTo(LongWaiting(0, 0, 3))
        assertThat(longWaitingRelay.asked).containsExactly("books")
    }

    @Test
    fun countsAModuleThatDoesNotAnswerAsNothingWaiting() {
        longWaitingRelay.finance = null
        longWaitingRelay.books = 4

        val longWaiting = toCheckReminder.longWaiting(phoneConnection, listOf(AppModule.BOOKS, AppModule.FINANCE))

        assertThat(longWaiting).isEqualTo(LongWaiting(0, 0, 4))
    }

    @Test
    fun hasNothingToRemindAboutWhenNothingWaitsLong() {
        val longWaiting = toCheckReminder.longWaiting(phoneConnection, listOf(AppModule.BOOKS, AppModule.FINANCE))

        assertThat(longWaiting.isEmpty()).isTrue()
    }
}
