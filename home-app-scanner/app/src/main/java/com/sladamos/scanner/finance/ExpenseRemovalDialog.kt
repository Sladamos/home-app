package com.sladamos.scanner.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R

class ExpenseRemovalDialog(private val homeAppLook: HomeAppLook) {

    @Composable
    fun Content(text: String, onCancel: () -> Unit, onRemove: () -> Unit) {
        Dialog(onDismissRequest = onCancel) {
            Surface(shape = RoundedCornerShape(24.dp), color = homeAppLook.homeAppColors.surface) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        stringResource(R.string.finance_remove_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = homeAppLook.homeAppColors.text,
                    )
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = homeAppLook.homeAppColors.muted,
                    )
                    homeAppLook.homeAppParts.PrimaryButton(stringResource(R.string.remove), onRemove)
                    homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.cancel), onCancel)
                }
            }
        }
    }
}
