package com.sladamos.scanner

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class CameraPermissionScreen(private val homeAppParts: HomeAppParts, private val homeAppColors: HomeAppColors) {

    @Composable
    fun Content(denied: Boolean, onAllow: () -> Unit) {
        val context = LocalContext.current
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            homeAppParts.Hamster(112.dp)
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.camera_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(if (denied) R.string.camera_denied else R.string.camera_needed),
                style = MaterialTheme.typography.bodyLarge,
                color = homeAppColors.muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            if (denied) {
                homeAppParts.PrimaryButton(stringResource(R.string.camera_settings)) {
                    val settings = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(settings)
                }
            } else {
                homeAppParts.PrimaryButton(stringResource(R.string.camera_allow), onAllow)
            }
        }
    }
}
