package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R

class AgendaRows(private val homeAppLook: HomeAppLook) {

    private val homeAppColors = homeAppLook.homeAppColors
    private val corner = 16.dp
    private val rowShape = RoundedCornerShape(corner)

    @Composable
    fun Heading(text: String, color: Color, count: Int?) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp)) {
            Text(
                text,
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                color = color,
            )
            count?.let { shown ->
                Text(shown.toString(), style = MaterialTheme.typography.titleSmall, color = color)
            }
        }
    }

    @Composable
    fun Sentence(text: String, sent: Boolean) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(homeAppColors.surface, rowShape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = homeAppColors.text,
            )
            Text(
                stringResource(if (sent) R.string.organizer_to_check else R.string.finance_waiting),
                style = MaterialTheme.typography.labelLarge,
                color = if (sent) homeAppColors.success else homeAppColors.warning,
            )
        }
    }

    @Composable
    fun Task(agendaTask: AgendaTask, agendaText: AgendaText, onOpen: () -> Unit) {
        Box(modifier = Modifier.fillMaxWidth().clip(rowShape).background(homeAppColors.surface)) {
            TaskLine(agendaTask, agendaText, onOpen) {
                agendaTask.due?.time?.let { time ->
                    Text(
                        agendaText.time(time),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = homeAppColors.text,
                    )
                }
            }
        }
    }

    @Composable
    fun Overdue(agendaTask: AgendaTask, agendaText: AgendaText, taskActions: TaskActions) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(rowShape)
                .background(homeAppColors.surface)
                .border(1.dp, homeAppColors.error.copy(alpha = 0.4f), rowShape),
        ) {
            TaskLine(agendaTask, agendaText, taskActions.open) {
                agendaTask.due?.let { due ->
                    Text(
                        agendaText.daysAgo(due.date),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = homeAppColors.error,
                    )
                }
            }
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val homeAppParts = homeAppLook.homeAppParts
                Box(modifier = Modifier.weight(1f)) {
                    homeAppParts.SecondaryButton(stringResource(R.string.organizer_move), taskActions.move)
                }
                Box(modifier = Modifier.weight(1f)) {
                    homeAppParts.SecondaryButton(stringResource(R.string.organizer_mark_done), taskActions.finish)
                }
            }
        }
    }

    @Composable
    fun Done(doneTask: DoneTask, onOpen: () -> Unit) {
        val line = homeAppColors.line
        Box(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(rowShape)
                .clickable(onClick = onOpen)
                .drawBehind {
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                    val stroke = Stroke(width = 2.dp.toPx(), pathEffect = dashes)
                    drawRoundRect(line, cornerRadius = CornerRadius(corner.toPx()), style = stroke)
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                doneTask.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = TextDecoration.LineThrough,
                color = homeAppColors.muted,
            )
        }
    }

    @Composable
    private fun TaskLine(
        agendaTask: AgendaTask,
        agendaText: AgendaText,
        onOpen: () -> Unit,
        ending: @Composable () -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(onClick = onOpen)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(agendaTask.title, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.text)
                agendaTask.recurrence?.let { recurrence ->
                    Recurrence(agendaText.recurrence(agendaTask, recurrence))
                }
            }
            ending()
        }
    }

    @Composable
    private fun Recurrence(text: String) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                painterResource(R.drawable.ic_repeat),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = homeAppColors.muted,
            )
            Text(text, style = MaterialTheme.typography.bodySmall, color = homeAppColors.muted)
        }
    }
}
