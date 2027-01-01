package com.sladamos.scanner.organizer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sladamos.scanner.AppModule
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import com.sladamos.scanner.ShownModules

class ReminderSettingsCard(
    private val reminderSettings: ReminderSettings,
    private val shownModules: ShownModules,
    private val homeAppLook: HomeAppLook,
) {

    private val cardShape = RoundedCornerShape(20.dp)
    private val homeAppColors = homeAppLook.homeAppColors
    private val organizerParts = OrganizerParts(homeAppLook)

    @Composable
    fun Content() {
        if (AppModule.ORGANIZER !in shownModules.modules) {
            return
        }
        val context = LocalContext.current
        var notificationsAllowed by remember { mutableStateOf(notificationsAllowed(context)) }
        val asking = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            notificationsAllowed = allowed
        }
        LifecycleResumeEffect(Unit) {
            notificationsAllowed = notificationsAllowed(context)
            onPauseOrDispose { }
        }
        val on = reminderSettings.choice.on
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(homeAppColors.surface, cardShape)
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = if (on) 20.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemindSwitch(on) { changed ->
                reminderSettings.turn(changed)
                if (changed && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    asking.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (on) {
                Intervals()
                ImportantSoundChoice()
                if (!notificationsAllowed) {
                    homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_allow_notifications)) {
                        openNotificationSettings(context)
                    }
                }
                ExactAlarmsButton(ExactAlarms(context))
            }
        }
    }

    @Composable
    private fun RemindSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.organizer_remind_switch),
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
            Switch(checked = on, onCheckedChange = null, colors = homeAppColors.switchColors())
        }
    }

    @Composable
    private fun Intervals() {
        organizerParts.Label(stringResource(R.string.organizer_check_every))
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CheckInterval.entries.forEach { checkInterval ->
                val selected = checkInterval == reminderSettings.choice.checkInterval
                organizerParts.ChoiceChip(stringResource(checkInterval.label), selected) {
                    reminderSettings.checkEvery(checkInterval)
                }
            }
        }
    }

    @Composable
    private fun ImportantSoundChoice() {
        val context = LocalContext.current
        val choosing = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { chosen ->
            chosen?.let { uri -> reminderSettings.ringImportantWith(keptSound(context, uri)) }
        }
        organizerParts.Label(stringResource(R.string.organizer_important_sound))
        val soundName = reminderSettings.choice.importantSound?.name
            ?: stringResource(R.string.organizer_important_sound_ringtone)
        Text(soundName, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.text)
        homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_important_sound_choose)) {
            choosing.launch(arrayOf("audio/*"))
        }
    }

    private fun keptSound(context: Context, uri: Uri): ImportantSound {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        return ImportantSound(uri.toString(), name ?: uri.lastPathSegment.orEmpty())
    }

    @Composable
    private fun ExactAlarmsButton(exactAlarms: ExactAlarms) {
        var allowed by remember { mutableStateOf(exactAlarms.allowed()) }
        LifecycleResumeEffect(Unit) {
            allowed = exactAlarms.allowed()
            onPauseOrDispose { }
        }
        if (!allowed) {
            homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_allow_alarms)) {
                exactAlarms.askForThem()
            }
        }
    }

    private fun notificationsAllowed(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openNotificationSettings(context: Context) {
        val settings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        context.startActivity(settings)
    }
}
