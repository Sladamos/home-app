package com.sladamos.scanner

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

class HomeAppTheme(private val homeAppColors: HomeAppColors) {

    @Composable
    fun Content(content: @Composable () -> Unit) {
        val colorScheme = darkColorScheme(
            primary = homeAppColors.accent,
            onPrimary = homeAppColors.onPrimary,
            background = homeAppColors.background,
            onBackground = homeAppColors.text,
            surface = homeAppColors.surface,
            onSurface = homeAppColors.text,
            surfaceContainerHigh = homeAppColors.raisedSurface,
            onSurfaceVariant = homeAppColors.muted,
            outline = homeAppColors.line,
            error = homeAppColors.error,
        )
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
