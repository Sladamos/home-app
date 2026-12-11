package com.sladamos.scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class BrightnessScale {

    private val width = 180.dp
    private val height = 40.dp
    private val distanceFromTouch = 52.dp
    private val lineWidth = 2.dp
    private val sunRadius = 6.dp
    private val rayLength = 4.dp
    private val rays = 8
    private val sunColor = Color(0xFFFFD54F)
    private val lineColor = Color.White

    @Composable
    fun Content(touched: Offset, brightnessPlace: Float) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val corner = with(LocalDensity.current) {
                val widest = (constraints.maxWidth - width.toPx()).coerceAtLeast(0f)
                val left = (touched.x - width.toPx() / 2).coerceIn(0f, widest)
                IntOffset(left.roundToInt(), (touched.y + distanceFromTouch.toPx()).roundToInt())
            }
            Canvas(modifier = Modifier.offset { corner }.size(width, height)) {
                drawScale(brightnessPlace)
            }
        }
    }

    private fun DrawScope.drawScale(brightnessPlace: Float) {
        val sunReach = (sunRadius + rayLength * 2).toPx()
        val sunX = sunReach + brightnessPlace * (size.width - 2 * sunReach)
        val middle = size.height / 2
        val stroke = lineWidth.toPx()
        drawLine(lineColor, Offset(0f, middle), Offset(sunX - sunReach, middle), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(sunX + sunReach, middle), Offset(size.width, middle), stroke, StrokeCap.Round)
        drawSun(Offset(sunX, middle))
    }

    private fun DrawScope.drawSun(center: Offset) {
        drawCircle(sunColor, sunRadius.toPx(), center)
        val rayStart = (sunRadius + rayLength / 2).toPx()
        val rayEnd = rayStart + rayLength.toPx()
        repeat(rays) { ray ->
            val angle = 2 * PI * ray / rays
            val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            drawLine(
                sunColor,
                center + direction * rayStart,
                center + direction * rayEnd,
                lineWidth.toPx(),
                StrokeCap.Round,
            )
        }
    }
}
