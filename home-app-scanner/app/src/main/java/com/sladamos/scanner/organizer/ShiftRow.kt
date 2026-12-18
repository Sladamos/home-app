package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppColors
import com.sladamos.scanner.R

class ShiftRow(private val organizerParts: OrganizerParts, private val homeAppColors: HomeAppColors) {

    private val fieldShape = RoundedCornerShape(12.dp)
    private val mostDigits = 2
    private val choiceMark = "▾"
    private val units = mapOf(
        PeriodUnit.DAY to R.string.organizer_days,
        PeriodUnit.WEEK to R.string.organizer_weeks,
        PeriodUnit.MONTH to R.string.organizer_months,
    )

    @Composable
    fun Content(onShift: (Long, PeriodUnit) -> Unit) {
        var count by remember { mutableStateOf("3") }
        var unit by remember { mutableStateOf(PeriodUnit.DAY) }
        val shift = { direction: Long ->
            val written = count.toLongOrNull()?.coerceAtLeast(1) ?: 1
            count = written.toString()
            onShift(direction * written, unit)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                organizerParts.Label(stringResource(R.string.organizer_by))
                CountField(count) { written -> count = written.filter { sign -> sign.isDigit() }.take(mostDigits) }
                UnitMenu(unit) { chosen -> unit = chosen }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                organizerParts.Chip(stringResource(R.string.organizer_backward), Modifier) { shift(-1) }
                organizerParts.Chip(stringResource(R.string.organizer_forward), Modifier) { shift(1) }
            }
        }
    }

    @Composable
    private fun CountField(count: String, onChange: (String) -> Unit) {
        val label = stringResource(R.string.organizer_how_many)
        BasicTextField(
            value = count,
            onValueChange = onChange,
            modifier = Modifier.width(56.dp).semantics { contentDescription = label },
            textStyle = MaterialTheme.typography.bodyLarge
                .copy(color = homeAppColors.text, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(homeAppColors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            decorationBox = { field ->
                Box(
                    modifier = Modifier.heightIn(min = 48.dp)
                        .background(homeAppColors.surface, fieldShape)
                        .border(1.dp, homeAppColors.line, fieldShape)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { field() }
            },
        )
    }

    @Composable
    private fun UnitMenu(selected: PeriodUnit, onSelect: (PeriodUnit) -> Unit) {
        var opened by remember { mutableStateOf(false) }
        Box {
            organizerParts.Chip("${stringResource(units.getValue(selected))} $choiceMark", Modifier) { opened = true }
            DropdownMenu(expanded = opened, onDismissRequest = { opened = false }) {
                units.forEach { (unit, label) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label)) },
                        onClick = {
                            onSelect(unit)
                            opened = false
                        },
                    )
                }
            }
        }
    }
}
