package com.sladamos.scanner.tocheck

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppColors
import com.sladamos.scanner.R

class ToCheckReminderSwitch(
    private val toCheckReminderPreference: ToCheckReminderPreference,
    private val homeAppColors: HomeAppColors,
) {

    private val cardShape = RoundedCornerShape(20.dp)

    @Composable
    fun Content() {
        var on by remember { mutableStateOf(toCheckReminderPreference.isOn()) }
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(homeAppColors.surface, cardShape)
                .heightIn(min = 72.dp)
                .toggleable(value = on, role = Role.Switch) { changed ->
                    on = changed
                    toCheckReminderPreference.save(changed)
                }
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.to_check_switch),
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
            Switch(
                checked = on,
                onCheckedChange = null,
                colors = homeAppColors.switchColors(),
            )
        }
    }
}
