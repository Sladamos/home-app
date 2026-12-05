package com.sladamos.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

class NoticeDialog(private val homeAppParts: HomeAppParts, private val homeAppColors: HomeAppColors) {

    @Composable
    fun Content(scannerNotice: ScannerNotice, onDismiss: () -> Unit) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(shape = RoundedCornerShape(24.dp), color = homeAppColors.surface) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    homeAppParts.Hamster(72.dp)
                    Text(
                        stringResource(scannerNotice.title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = homeAppColors.text,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(scannerNotice.text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = homeAppColors.muted,
                        textAlign = TextAlign.Center,
                    )
                    homeAppParts.PrimaryButton(stringResource(R.string.ok), onDismiss)
                }
            }
        }
    }
}
