package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ExpenseDeliveryTest {

    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")
    private val expenseStore = InMemoryExpenseStore()
    private val expenseRelay = PlayedExpenseRelay()
    private val expenseDelivery = ExpenseDelivery(expenseStore, expenseRelay)

    @Test
    fun sendsWaitingExpensesFromTheOldestAndOnlyOnce() {
        expenseStore.expenses = listOf(expense("chleb 5"), expense("lidl 80"))

        assertThat(expenseDelivery.deliverWaiting(phoneConnection)).isEqualTo(ExpenseAnswer.ADDED)
        expenseDelivery.deliverWaiting(phoneConnection)

        assertThat(expenseRelay.sent).containsExactly("chleb 5", "lidl 80")
        assertThat(waitingTexts()).isEmpty()
    }

    @Test
    fun keepsTheRestWaitingWhenTheInternetIsGone() {
        expenseStore.expenses = listOf(expense("chleb 5"), expense("lidl 80"), expense("kino 35"))
        expenseRelay.answersByText["lidl 80"] = ExpenseAnswer.NOT_DELIVERED

        assertThat(expenseDelivery.deliverWaiting(phoneConnection)).isEqualTo(ExpenseAnswer.NOT_DELIVERED)

        assertThat(expenseRelay.sent).containsExactly("chleb 5", "lidl 80")
        assertThat(waitingTexts()).containsExactly("lidl 80", "kino 35")
    }

    @Test
    fun sendsTheOthersWhenOneIsRefused() {
        expenseStore.expenses = listOf(expense("?"), expense("lidl 80"))
        expenseRelay.answersByText["?"] = ExpenseAnswer.WRONG_EXPENSE

        assertThat(expenseDelivery.deliverWaiting(phoneConnection)).isEqualTo(ExpenseAnswer.ADDED)

        assertThat(waitingTexts()).containsExactly("?")
    }

    @Test
    fun neverSendsExpensesWrittenForAnotherHomeApp() {
        expenseStore.expenses = listOf(expense("chleb 5").copy(projectUrl = "https://other.supabase.co"))

        expenseDelivery.deliverWaiting(phoneConnection)

        assertThat(expenseRelay.sent).isEmpty()
    }

    @Test
    fun remembersTheLastTwentySentExpensesAndEveryWaitingOne() {
        expenseStore.expenses = (1..25).map { number -> expense("kawa $number") } + expense("?")
        expenseRelay.answersByText["?"] = ExpenseAnswer.WRONG_EXPENSE

        expenseDelivery.deliverWaiting(phoneConnection)

        val texts = expenseStore.expenses.map { writtenExpense -> writtenExpense.text }
        assertThat(texts).isEqualTo((6..25).map { number -> "kawa $number" } + "?")
    }

    private fun waitingTexts(): List<String> {
        return expenseStore.expenses.filter { writtenExpense -> !writtenExpense.sent }.map { waiting -> waiting.text }
    }

    private fun expense(text: String): WrittenExpense {
        return WrittenExpense(text, phoneConnection.projectUrl, text, LocalDate.of(2026, 12, 14), false)
    }
}
