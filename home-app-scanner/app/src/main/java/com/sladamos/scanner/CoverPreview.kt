package com.sladamos.scanner

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class CoverPreview(
    private val scannerController: ScannerController,
    private val homeAppParts: HomeAppParts,
    private val homeAppColors: HomeAppColors,
) {

    private val panelShape = RoundedCornerShape(24.dp)

    @Composable
    fun Content(cover: Bitmap) {
        val coverImage = remember(cover) { cover.asImageBitmap() }
        Column(
            modifier = Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.cover_preview_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
            Image(
                bitmap = coverImage,
                contentDescription = stringResource(R.string.cover_preview_title),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentScale = ContentScale.Fit,
            )
            Column(
                modifier = Modifier.fillMaxWidth().background(homeAppColors.surface, panelShape).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.cover_preview_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = homeAppColors.muted,
                )
                homeAppParts.PrimaryButton(stringResource(R.string.cover_send)) { scannerController.sendCover() }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        homeAppParts.SecondaryButton(stringResource(R.string.cover_fix_corners)) { scannerController.fixCorners() }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        homeAppParts.SecondaryButton(stringResource(R.string.cancel)) { scannerController.coverCancelled() }
                    }
                }
            }
        }
    }
}
