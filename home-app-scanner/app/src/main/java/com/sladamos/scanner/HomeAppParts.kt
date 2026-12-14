package com.sladamos.scanner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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

    @Composable
    fun IconButton(icon: Int, label: String, onClick: () -> Unit) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = label, tint = homeAppColors.text)
        }
    }

    @Composable
    fun CameraBadge() {
        Row(
            modifier = Modifier.background(homeAppColors.cameraShade, RoundedCornerShape(50))
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Hamster(36.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
        }
    }

    @Composable
    fun Viewfinder(ratio: Float, widthShare: Float) {
        Box(
            modifier = Modifier.fillMaxWidth(widthShare)
                .aspectRatio(ratio)
                .border(3.dp, homeAppColors.viewfinder, RoundedCornerShape(24.dp)),
        )
    }
}
