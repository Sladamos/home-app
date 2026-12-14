package com.sladamos.scanner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp

class PageHeader(private val homeAppParts: HomeAppParts, private val homeAppColors: HomeAppColors) {

    @Composable
    fun Start(openSettings: (() -> Unit)?) {
        HeaderRow {
            homeAppParts.Hamster(44.dp)
            Title(stringResource(R.string.app_name), Modifier.weight(1f))
            if (openSettings != null) {
                IconButton(R.drawable.ic_settings, stringResource(R.string.settings), openSettings)
            }
        }
    }

    @Composable
    fun Page(title: String, goBack: () -> Unit) {
        HeaderRow {
            IconButton(R.drawable.ic_back, stringResource(R.string.back), goBack)
            Title(title, Modifier.weight(1f))
        }
    }

    @Composable
    private fun HeaderRow(content: @Composable RowScope.() -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }

    @Composable
    private fun Title(title: String, modifier: Modifier) {
        Text(
            title,
            modifier = modifier,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = homeAppColors.text,
        )
    }

    @Composable
    private fun IconButton(icon: Int, label: String, onClick: () -> Unit) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = label, tint = homeAppColors.text)
        }
    }
}
