package com.sladamos.scanner.finance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.AppNavigation
import com.sladamos.scanner.AppPage
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.PageHeader
import com.sladamos.scanner.R
import com.sladamos.scanner.VoiceInput
import com.sladamos.scanner.WhileVisible
import java.time.format.DateTimeFormatter

class FinanceScreen(
    private val financeController: FinanceController,
    private val appNavigation: AppNavigation,
    private val pageHeader: PageHeader,
    private val homeAppLook: HomeAppLook,
) {

    private val repeatMillis = 10_000L
    private val rowShape = RoundedCornerShape(16.dp)
    private val fieldShape = RoundedCornerShape(14.dp)
    private val dayPattern = "d MMMM"
    private val whileVisible = WhileVisible()
    private val voiceInput = VoiceInput(financeController)
    private val expenseRemovalDialog = ExpenseRemovalDialog(homeAppLook)

    @Composable
    fun Content() {
        val financeState = financeController.financeState
        var removed by remember { mutableStateOf<WrittenExpense?>(null) }
        val goBack = { appNavigation.open(AppPage.START) }
        BackHandler(onBack = goBack)
        whileVisible.Repeat(repeatMillis) { financeController.sendWaiting() }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            pageHeader.Page(stringResource(R.string.finance), goBack)
            ExpenseField(financeState.text)
            homeAppLook.homeAppParts.PrimaryButton(stringResource(R.string.save)) { financeController.save() }
            financeState.notice?.let { notice ->
                Text(
                    stringResource(notice.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = homeAppLook.homeAppColors.warning,
                )
            }
            if (!financeState.computerAnswered) {
                Text(
                    stringResource(R.string.finance_computer_unreachable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = homeAppLook.homeAppColors.warning,
                )
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(financeState.expenses, key = { writtenExpense -> writtenExpense.id }) { writtenExpense ->
                    ExpenseRow(writtenExpense) { removed = writtenExpense }
                }
                items(financeState.onComputer, key = { waitingExpense -> waitingExpense.id }) { waitingExpense ->
                    ComputerRow(waitingExpense)
                }
            }
            homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.finish)) { finish() }
        }
        removed?.let { writtenExpense ->
            expenseRemovalDialog.Content(writtenExpense.text, { removed = null }) {
                financeController.remove(writtenExpense.id)
                removed = null
            }
        }
    }

    private fun finish() {
        financeController.finish()
        appNavigation.open(AppPage.START)
    }

    @Composable
    private fun ExpenseField(text: String) {
        val listen = voiceInput.listening()
        OutlinedTextField(
            value = text,
            onValueChange = { written -> financeController.write(written) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.finance_example)) },
            trailingIcon = {
                homeAppLook.homeAppParts.IconButton(R.drawable.ic_mic, stringResource(R.string.dictate), listen)
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { financeController.save() }),
            singleLine = true,
            shape = fieldShape,
        )
    }

    @Composable
    private fun ExpenseRow(writtenExpense: WrittenExpense, onRemove: () -> Unit) {
        val homeAppColors = homeAppLook.homeAppColors
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(homeAppColors.surface, rowShape)
                .padding(start = 16.dp, end = if (writtenExpense.sent) 16.dp else 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(writtenExpense.text, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.text)
                val dayFormat = DateTimeFormatter.ofPattern(dayPattern, LocalConfiguration.current.locales[0])
                Text(
                    writtenExpense.writtenOn.format(dayFormat),
                    style = MaterialTheme.typography.bodySmall,
                    color = homeAppColors.muted,
                )
            }
            Text(
                stringResource(statusOf(writtenExpense)),
                style = MaterialTheme.typography.labelLarge,
                color = if (writtenExpense.sent) homeAppColors.success else homeAppColors.warning,
            )
            if (!writtenExpense.sent) {
                homeAppLook.homeAppParts.IconButton(R.drawable.ic_close, stringResource(R.string.remove), onRemove)
            }
        }
    }

    @Composable
    private fun ComputerRow(waitingExpense: WaitingExpense) {
        val homeAppColors = homeAppLook.homeAppColors
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(homeAppColors.surface, rowShape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(waitingExpense.text, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.text)
                val dayFormat = DateTimeFormatter.ofPattern(dayPattern, LocalConfiguration.current.locales[0])
                Text(
                    waitingExpense.writtenOn.format(dayFormat),
                    style = MaterialTheme.typography.bodySmall,
                    color = homeAppColors.muted,
                )
            }
            Text(
                stringResource(R.string.status_sent),
                style = MaterialTheme.typography.labelLarge,
                color = homeAppColors.success,
            )
        }
    }

    private fun statusOf(writtenExpense: WrittenExpense): Int {
        if (writtenExpense.sent) {
            return R.string.status_sent
        }
        return if (financeController.financeState.sending) R.string.status_sending else R.string.finance_waiting
    }
}
