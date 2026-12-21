package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

class MonthPicker(private val homeAppLook: HomeAppLook) {

    private val homeAppColors = homeAppLook.homeAppColors
    private val homeAppParts = homeAppLook.homeAppParts
    private val typedField = TypedField(R.string.organizer_type_day, R.string.organizer_day_example)

    @Composable
    fun Content(selected: LocalDate?, today: LocalDate, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
        var month by remember { mutableStateOf(YearMonth.from(selected ?: today)) }
        var typedText by remember { mutableStateOf(TypedText(TypedDayReader(today))) }
        val confirm = {
            val typedDay = typedText.value
            if (typedDay == null) typedText = typedText.refuse() else onPick(typedDay)
        }
        Dialog(onDismissRequest = onClose) {
            Surface(shape = RoundedCornerShape(28.dp), color = homeAppColors.raisedSurface) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    typedField.Content(typedText, { typed ->
                        typedText = typed
                        typed.value?.let { day -> month = YearMonth.from(day) }
                    }, confirm)
                    MonthRow(month) { shown -> month = shown }
                    Column {
                        WeekdayRow()
                        MonthDays(month).weeks().forEach { week ->
                            WeekRow(week, typedText.value ?: selected, onPick)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            homeAppParts.SecondaryButton(stringResource(R.string.cancel), onClose)
                        }
                        if (!typedText.empty) {
                            Box(modifier = Modifier.weight(1f)) {
                                homeAppParts.PrimaryButton(stringResource(R.string.ok), confirm)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MonthRow(month: YearMonth, onChange: (YearMonth) -> Unit) {
        val locale = LocalConfiguration.current.locales[0]
        val name = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        Row(verticalAlignment = Alignment.CenterVertically) {
            homeAppParts.IconButton(R.drawable.ic_previous, stringResource(R.string.organizer_previous_month)) {
                onChange(month.minusMonths(1))
            }
            Text(
                name.replaceFirstChar { letter -> letter.titlecase(locale) },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = homeAppColors.text,
            )
            homeAppParts.IconButton(R.drawable.ic_next, stringResource(R.string.organizer_next_month)) {
                onChange(month.plusMonths(1))
            }
        }
    }

    @Composable
    private fun WeekdayRow() {
        val locale = LocalConfiguration.current.locales[0]
        Row {
            DayOfWeek.entries.forEach { dayOfWeek ->
                Text(
                    dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = homeAppColors.muted,
                )
            }
        }
    }

    @Composable
    private fun WeekRow(week: List<LocalDate?>, selected: LocalDate?, onPick: (LocalDate) -> Unit) {
        Row {
            week.forEach { day ->
                Box(modifier = Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                    day?.let { date -> DayButton(date, date == selected, onPick) }
                }
            }
        }
    }

    @Composable
    private fun DayButton(date: LocalDate, selected: Boolean, onPick: (LocalDate) -> Unit) {
        val shown = Modifier.fillMaxWidth().height(44.dp).clip(CircleShape)
        val coloured = if (selected) shown.background(homeAppColors.primary) else shown
        Box(
            modifier = coloured.selectable(selected = selected, onClick = { onPick(date) }),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) homeAppColors.onPrimary else homeAppColors.text,
            )
        }
    }
}
