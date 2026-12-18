package com.sladamos.scanner

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

class HomeAppColors {
    val background = Color(0xFF15121C)
    val surface = Color(0xFF1D1927)
    val raisedSurface = Color(0xFF272137)
    val line = Color(0xFF3A3250)
    val text = Color(0xFFECE8F4)
    val muted = Color(0xFFA59CB8)
    val accent = Color(0xFFB794FF)
    val success = Color(0xFF7EE2A8)
    val warning = Color(0xFFFFD27A)
    val error = Color(0xFFFF9A9A)
    val onPrimary = Color.White
    val onText = Color(0xFF6D28D9)
    val cameraShade = Color(0x99000000)
    val viewfinder = Color(0xE6FFFFFF)
    val finance = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF0F766E)))
    val organizer = Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFF92400E)))
    val primary = Brush.linearGradient(listOf(Color(0xFF9D6BFF), Color(0xFF6D28D9)))

    @Composable
    fun switchColors(): SwitchColors {
        return SwitchDefaults.colors(
            checkedTrackColor = accent,
            uncheckedThumbColor = muted,
            uncheckedTrackColor = raisedSurface,
            uncheckedBorderColor = muted,
            disabledCheckedTrackColor = accent.copy(alpha = 0.5f),
            disabledCheckedThumbColor = text,
        )
    }
}
