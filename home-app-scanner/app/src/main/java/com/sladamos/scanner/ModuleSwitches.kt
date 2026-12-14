package com.sladamos.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class ModuleSwitches(private val shownModules: ShownModules, private val homeAppColors: HomeAppColors) {

    private val cardShape = RoundedCornerShape(20.dp)

    @Composable
    fun Content() {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(homeAppColors.surface, cardShape)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            AppModule.entries.forEach { appModule -> ModuleRow(appModule) }
        }
    }

    @Composable
    private fun ModuleRow(appModule: AppModule) {
        val shown = appModule in shownModules.modules
        val enabled = shownModules.canChange(appModule)
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = shown, enabled = enabled, role = Role.Switch) { on ->
                    shownModules.change(appModule, on)
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(appModule.title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
            Switch(
                checked = shown,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = homeAppColors.accent,
                    disabledCheckedTrackColor = homeAppColors.accent.copy(alpha = 0.5f),
                    disabledCheckedThumbColor = homeAppColors.text,
                ),
            )
        }
    }
}
