package com.sladamos.scanner.organizer.note

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.R

class NotePaper {

    val ink = Color(0xFF33291C)
    val handwriting = FontFamily(Font(R.font.patrick_hand))
    private val cornerSize = 18.dp
    private val tapeSize = DpSize(64.dp, 18.dp)
    private val tilts = listOf(-1.2f, 0.8f, -0.5f, 1.3f)
    private val cutCorner = CutCornerShape(bottomEnd = cornerSize)

    fun sheet(modifier: Modifier, paper: Color): Modifier {
        return modifier.shadow(6.dp, cutCorner, clip = false)
            .background(shaded(paper), cutCorner)
            .drawBehind { drawCorner(paper) }
    }

    fun tiltOf(noteId: String): Float = tilts[noteId.sumOf { letter -> letter.code } % tilts.size]

    @Composable
    fun Tape(modifier: Modifier) {
        val light = Color.White
        val stripes = listOf(light.copy(alpha = 0.4f), light.copy(alpha = 0.55f), light.copy(alpha = 0.4f))
        Box(modifier.size(tapeSize).background(Brush.horizontalGradient(stripes)))
    }

    private fun shaded(paper: Color): Brush {
        return Brush.verticalGradient(
            0f to lerp(paper, Color.White, 0.3f),
            0.45f to paper,
            1f to lerp(paper, Color.Black, 0.05f),
        )
    }

    private fun DrawScope.drawCorner(paper: Color) {
        val corner = cornerSize.toPx()
        val fold = Path().apply {
            moveTo(size.width - corner, size.height)
            lineTo(size.width - corner, size.height - corner)
            lineTo(size.width, size.height - corner)
            close()
        }
        drawPath(fold, lerp(paper, Color.Black, 0.2f))
    }
}
