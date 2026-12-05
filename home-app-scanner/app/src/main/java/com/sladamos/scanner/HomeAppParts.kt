package com.sladamos.scanner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

class HomeAppParts(private val homeAppColors: HomeAppColors) {

    private val buttonShape = RoundedCornerShape(14.dp)

    @Composable
    fun Hamster(size: Dp) {
        Image(
            painter = painterResource(R.drawable.hamster_photo),
            contentDescription = stringResource(R.string.hamster),
            modifier = Modifier.size(size).clip(CircleShape).border(2.dp, homeAppColors.accent, CircleShape),
        )
    }

    @Composable
    fun PrimaryButton(text: String, onClick: () -> Unit) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(buttonShape)
                .background(homeAppColors.primary)
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                color = homeAppColors.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    @Composable
    fun SecondaryButton(text: String, onClick: () -> Unit) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(buttonShape)
                .border(1.dp, homeAppColors.line, buttonShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = homeAppColors.text, style = MaterialTheme.typography.titleSmall)
        }
    }
}
