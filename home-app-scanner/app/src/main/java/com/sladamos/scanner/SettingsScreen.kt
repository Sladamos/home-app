package com.sladamos.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.connection.ConnectionController

class SettingsScreen(
    private val appNavigation: AppNavigation,
    private val connectionController: ConnectionController,
    private val pageHeader: PageHeader,
    private val settingsParts: SettingsParts,
    private val homeAppLook: HomeAppLook,
) {

    private val cardShape = RoundedCornerShape(20.dp)

    @Composable
    fun Content() {
        var disconnecting by remember { mutableStateOf(false) }
        val goBack = { appNavigation.open(AppPage.START) }
        BackHandler(onBack = goBack)
        Column(
            modifier = Modifier.fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            pageHeader.Page(stringResource(R.string.settings), goBack)
            Column(
                modifier = Modifier.fillMaxWidth().background(homeAppLook.homeAppColors.surface, cardShape).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ComputerRow()
                if (disconnecting) {
                    Text(
                        stringResource(R.string.disconnect_question),
                        style = MaterialTheme.typography.bodyLarge,
                        color = homeAppLook.homeAppColors.text,
                    )
                    homeAppLook.homeAppParts.PrimaryButton(stringResource(R.string.disconnect_sure)) {
                        appNavigation.open(AppPage.START)
                        connectionController.disconnect()
                    }
                    homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.cancel)) { disconnecting = false }
                } else {
                    homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.disconnect)) { disconnecting = true }
                }
            }
            settingsParts.moduleSwitches.Content()
            settingsParts.reminderSettingsCard.Content()
            settingsParts.toCheckReminderSwitch.Content()
            settingsParts.previousVersionButton.Content()
        }
    }

    @Composable
    private fun ComputerRow() {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.computer),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppLook.homeAppColors.text,
            )
            Text(
                stringResource(R.string.computer_connected),
                style = MaterialTheme.typography.labelLarge,
                color = homeAppLook.homeAppColors.success,
            )
        }
    }
}
