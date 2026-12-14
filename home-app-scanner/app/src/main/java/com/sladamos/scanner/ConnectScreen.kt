package com.sladamos.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.connection.ConnectionController

class ConnectScreen(
    private val connectionController: ConnectionController,
    private val cameraAccess: CameraAccess,
    private val previousVersionButton: PreviousVersionButton,
    private val homeAppLook: HomeAppLook,
) {

    private val panelShape = RoundedCornerShape(24.dp)
    private val cameraPreview = CameraPreview(
        { rawValue -> connectionController.onCode(rawValue) },
        PhotoCapture(PhotoTurn(), PhotoCrop()),
        { false },
    )

    @Composable
    fun Content() {
        cameraAccess.Content { Camera() }
    }

    @Composable
    private fun Camera() {
        val connectionState = connectionController.connectionState
        cameraPreview.Content(Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            homeAppLook.homeAppParts.CameraBadge()
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                homeAppLook.homeAppParts.Viewfinder(1f, 0.65f)
            }
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(homeAppLook.homeAppColors.surface, panelShape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                connectionState.notice?.let { notice -> Notice(stringResource(notice.text)) }
                Text(
                    stringResource(if (connectionState.connecting) R.string.connecting else R.string.connect_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = homeAppLook.homeAppColors.text,
                )
                Text(
                    stringResource(R.string.connect_where),
                    style = MaterialTheme.typography.bodyLarge,
                    color = homeAppLook.homeAppColors.muted,
                )
                previousVersionButton.Content()
            }
        }
    }

    @Composable
    private fun Notice(text: String) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = homeAppLook.homeAppColors.warning,
        )
    }
}
