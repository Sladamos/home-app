package com.sladamos.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class StartScreen(
    private val appNavigation: AppNavigation,
    private val shownModules: ShownModules,
    private val pageHeader: PageHeader,
    private val homeAppColors: HomeAppColors,
) {

    private val tileShape = RoundedCornerShape(24.dp)

    @Composable
    fun Content() {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            pageHeader.Start { appNavigation.open(AppPage.SETTINGS) }
            shownModules.modules.forEach { appModule -> ModuleTile(appModule) }
        }
    }

    @Composable
    private fun ModuleTile(appModule: AppModule) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 120.dp)
                .clip(tileShape)
                .background(colorsOf(appModule))
                .clickable { appNavigation.open(appModule.page) }
                .padding(24.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Text(
                stringResource(appModule.title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.onPrimary,
            )
        }
    }

    private fun colorsOf(appModule: AppModule): Brush {
        return when (appModule) {
            AppModule.BOOKS -> homeAppColors.primary
            AppModule.FINANCE -> homeAppColors.finance
            AppModule.ORGANIZER -> homeAppColors.organizer
        }
    }
}
