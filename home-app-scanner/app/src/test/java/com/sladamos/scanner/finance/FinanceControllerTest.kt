package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.ConnectionNotice
import com.sladamos.scanner.connection.ConnectionTools
import com.sladamos.scanner.connection.InMemoryConnectionStore
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.connection.PhoneKeys
import com.sladamos.scanner.connection.PhonePairingCodeReader
import com.sladamos.scanner.connection.PlayedConnectionRelay
import com.sladamos.scanner.connection.SavedConnection
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FinanceControllerTest {

    private val today = LocalDate.of(2026, 12, 14)
    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")
    private val expenseStore = InMemoryExpenseStore()
    private val expenseRelay = PlayedExpenseRelay()
    private val expenseSendingSchedule = CountedExpenseSendingSchedule()
    private val coroutineScope = CoroutineScope(Dispatchers.Unconfined)
    private val connectionController = ConnectionController(
        ConnectionTools(
            PhonePairingCodeReader(),
            PlayedConnectionRelay(),
            InMemoryConnectionStore(SavedConnection(phoneConnection, null)),
            PhoneKeys(),
            Dispatchers.Unconfined,
        ),
        coroutineScope,
    )

    @Test
    fun savesAndSendsTheSentenceWithTheDayItWasWritten() {
        val financeController = controller()

        write(financeController, "  kebab 32 gotówką ")

        val saved = financeController.financeState.expenses.single()
        assertThat(saved.text).isEqualTo("kebab 32 gotówką")
        assertThat(saved.writtenOn).isEqualTo(today)
        assertThat(saved.sent).isTrue()
        assertThat(financeController.financeState.text).isEmpty()
        assertThat(expenseStore.draft).isEmpty()
    }

    @Test
    fun keepsTheExpenseAndSchedulesSendingWithoutInternet() {
        expenseRelay.answer = ExpenseAnswer.NOT_DELIVERED
        val financeController = controller()

        write(financeController, "kebab 32")

        assertThat(financeController.financeState.expenses.single().sent).isFalse()
        assertThat(financeController.financeState.sending).isFalse()
        assertThat(financeController.financeState.notice).isNull()
        assertThat(expenseSendingSchedule.schedules).isEqualTo(1)
    }

    @Test
    fun savesNothingFromAnEmptyField() {
        write(controller(), "   ")

        assertThat(expenseStore.expenses).isEmpty()
        assertThat(expenseSendingSchedule.schedules).isZero()
    }

    @Test
    fun keepsUnfinishedTextForTheNextStart() {
        controller().write("kebab")

        assertThat(controller().financeState.text).isEqualTo("kebab")
    }

    @Test
    fun dictationReplacesTheWrittenText() {
        val financeController = controller()
        financeController.write("lidl 80")

        financeController.dictated("kebab 32")
        financeController.dictated(" pizza 40 ")

        assertThat(financeController.financeState.text).isEqualTo("pizza 40")
    }

    @Test
    fun emptyDictationKeepsTheWrittenText() {
        val financeController = controller()
        financeController.write("lidl 80")

        financeController.dictated("  ")

        assertThat(financeController.financeState.text).isEqualTo("lidl 80")
    }

    @Test
    fun cutsATextThatIsTooLong() {
        val financeController = controller()

        financeController.write("k".repeat(400))

        assertThat(financeController.financeState.text).hasSize(300)
    }

    @Test
    fun showsTheNewestExpenseFirstAndRemovesAWaitingOne() {
        expenseRelay.answer = ExpenseAnswer.NOT_DELIVERED
        val financeController = controller()
        write(financeController, "chleb 5")
        write(financeController, "lidl 80")
        val (newest, oldest) = financeController.financeState.expenses
        assertThat(newest.text).isEqualTo("lidl 80")

        financeController.remove(newest.id)

        assertThat(financeController.financeState.expenses).containsExactly(oldest)
        assertThat(expenseStore.expenses).containsExactly(oldest)
    }

    @Test
    fun finishingForgetsSentExpensesAndKeepsTheOnesStillWaiting() {
        val financeController = controller()
        expenseRelay.answersByText["lidl 80"] = ExpenseAnswer.NOT_DELIVERED
        write(financeController, "chleb 5")
        write(financeController, "lidl 80")
        financeController.write("kino")

        financeController.finish()

        val waiting = expenseStore.expenses.single()
        assertThat(waiting.text).isEqualTo("lidl 80")
        assertThat(financeController.financeState.expenses).containsExactly(waiting)
        assertThat(financeController.financeState.text).isEqualTo("kino")
    }

    @Test
    fun finishingWithNothingWrittenLeavesNothing() {
        val financeController = controller()

        financeController.finish()

        assertThat(expenseStore.expenses).isEmpty()
        assertThat(financeController.financeState.expenses).isEmpty()
    }

    @Test
    fun tellsWhatToDoOnTheComputerAndStopsTellingAfterwards() {
        val financeController = controller()

        expenseRelay.answer = ExpenseAnswer.OLD_FINANCE
        write(financeController, "chleb 5")
        assertThat(financeController.financeState.notice).isEqualTo(FinanceNotice.OLD_FINANCE)

        expenseRelay.answer = ExpenseAnswer.TOO_MANY
        write(financeController, "lidl 80")
        assertThat(financeController.financeState.notice).isEqualTo(FinanceNotice.TOO_MANY)

        expenseRelay.answer = ExpenseAnswer.ADDED
        write(financeController, "kino 35")
        assertThat(financeController.financeState.notice).isNull()
        assertThat(expenseStore.expenses.map { writtenExpense -> writtenExpense.sent }).containsOnly(true)
    }

    @Test
    fun forgetsTheConnectionButNotTheExpenseAfterTheComputerDisconnected() {
        expenseRelay.answer = ExpenseAnswer.DISCONNECTED

        write(controller(), "chleb 5")

        assertThat(connectionController.connectionState.savedConnection).isNull()
        assertThat(connectionController.connectionState.notice).isEqualTo(ConnectionNotice.DISCONNECTED)
        assertThat(expenseStore.expenses.single().sent).isFalse()
    }

    private fun write(financeController: FinanceController, text: String) {
        financeController.write(text)
        financeController.save()
    }

    private fun controller(): FinanceController {
        val financeTools = FinanceTools(
            expenseStore,
            expenseRelay,
            expenseSendingSchedule,
            { today },
            Dispatchers.Unconfined,
        )
        return FinanceController(financeTools, connectionController, coroutineScope)
    }

    @Test
    fun showsWhatWaitsOnTheComputerWithoutRepeatingWhatThisPhoneSent() {
        val kebab = WaitingExpense("kebab-id", "kebab 32", today.minusDays(1))
        val lidl = WaitingExpense("lidl-id", "lidl 80", today)
        expenseRelay.onComputer = listOf(kebab, lidl)
        expenseStore.change { listOf(WrittenExpense("lidl-id", phoneConnection.projectUrl, "lidl 80", today, true)) }
        val financeController = controller()

        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.expenses.map { it.text }).containsExactly("lidl 80")
        assertThat(financeController.financeState.onComputer).containsExactly(kebab)
    }

    @Test
    fun keepsTheLastKnownListWhenTheComputerDoesNotAnswer() {
        val kebab = WaitingExpense("kebab-id", "kebab 32", today)
        expenseRelay.onComputer = listOf(kebab)
        val financeController = controller()
        runBlocking { financeController.sendWaiting() }

        expenseRelay.onComputer = null
        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.onComputer).containsExactly(kebab)
    }

    @Test
    fun dropsWhatWasApprovedOnTheComputer() {
        expenseRelay.onComputer = listOf(WaitingExpense("kebab-id", "kebab 32", today))
        val financeController = controller()
        runBlocking { financeController.sendWaiting() }

        expenseRelay.onComputer = emptyList()
        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.onComputer).isEmpty()
    }

    @Test
    fun tellsWhenTheComputerCouldNotBeChecked() {
        expenseRelay.onComputer = null
        val financeController = controller()

        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.computerAnswered).isEqualTo(false)
    }

    @Test
    fun stopsTellingOnceTheComputerAnswersAgain() {
        expenseRelay.onComputer = null
        val financeController = controller()
        runBlocking { financeController.sendWaiting() }

        expenseRelay.onComputer = emptyList()
        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.computerAnswered).isEqualTo(true)
    }

    @Test
    fun forgetsASentExpenseOnceTheComputerApprovedOrSkippedIt() {
        expenseStore.change {
            listOf(
                WrittenExpense("poznan-id", phoneConnection.projectUrl, "transport poznań 19,89", today, true),
                WrittenExpense("kebab-id", phoneConnection.projectUrl, "kebab 32", today, true),
            )
        }
        expenseRelay.onComputer = listOf(WaitingExpense("kebab-id", "kebab 32", today))
        val financeController = controller()

        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.expenses.map { it.text }).containsExactly("kebab 32")
        assertThat(expenseStore.read().map { it.id }).containsExactly("kebab-id")
    }

    @Test
    fun keepsAnExpenseThatWasNotSentYet() {
        expenseRelay.answer = ExpenseAnswer.OLD_FINANCE
        expenseStore.change { listOf(WrittenExpense("lidl-id", phoneConnection.projectUrl, "lidl 80", today, false)) }
        expenseRelay.onComputer = emptyList()
        val financeController = controller()

        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.expenses.map { it.text }).containsExactly("lidl 80")
    }

    @Test
    fun keepsSentExpensesWhenTheComputerDoesNotAnswer() {
        expenseStore.change { listOf(WrittenExpense("poznan-id", phoneConnection.projectUrl, "transport poznań 19,89", today, true)) }
        expenseRelay.onComputer = null
        val financeController = controller()

        runBlocking { financeController.sendWaiting() }

        assertThat(financeController.financeState.expenses.map { it.text }).containsExactly("transport poznań 19,89")
    }

    @Test
    fun keepsSentExpensesOfAnotherComputer() {
        expenseStore.change { listOf(WrittenExpense("other-id", "https://other.supabase.co", "obiad 40", today, true)) }
        expenseRelay.onComputer = emptyList()
        val financeController = controller()

        runBlocking { financeController.sendWaiting() }

        assertThat(expenseStore.read().map { it.id }).containsExactly("other-id")
    }
}
