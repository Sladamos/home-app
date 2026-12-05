package com.sladamos.scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

class CoverEditor(
    private val scannerController: ScannerController,
    private val homeAppParts: HomeAppParts,
    private val homeAppColors: HomeAppColors,
) {

    private val handleRadius = 13.dp
    private val fingerReach = 56.dp
    private val edgeWidth = 3.dp
    private val loupeRadius = 64.dp
    private val loupeZoom = 2.5f
    private val loupeTop = 72.dp
    private val panelShape = RoundedCornerShape(24.dp)

    @Composable
    fun Content(coverEdit: CoverEdit) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val photoFit = PhotoFit(coverEdit.photoSize(), constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                CornerCanvas(coverEdit, photoFit)
            }
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                Text(
                    stringResource(R.string.cover_edit_title),
                    modifier = Modifier.background(homeAppColors.cameraShade, panelShape).padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = homeAppColors.text,
                )
                Spacer(modifier = Modifier.weight(1f))
                Column(
                    modifier = Modifier.fillMaxWidth().background(homeAppColors.surface, panelShape).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(R.string.cover_edit_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = homeAppColors.muted,
                    )
                    homeAppParts.PrimaryButton(stringResource(R.string.cover_next)) { scannerController.previewCover() }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            homeAppParts.SecondaryButton(stringResource(R.string.cover_take_again)) {
                                scannerController.retakeCover()
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            homeAppParts.SecondaryButton(stringResource(R.string.cancel)) { scannerController.coverCancelled() }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun CornerCanvas(coverEdit: CoverEdit, photoFit: PhotoFit) {
        val density = LocalDensity.current
        val reach = with(density) { fingerReach.toPx() }
        val photo = remember(coverEdit.photo) { coverEdit.photo.asImageBitmap() }
        val latestEdit by rememberUpdatedState(coverEdit)
        var draggedCorner by remember { mutableStateOf<Int?>(null) }
        var finger by remember { mutableStateOf<CornerPoint?>(null) }
        Canvas(
            modifier = Modifier.fillMaxSize().pointerInput(photoFit.scale, photoFit.left, photoFit.top) {
                detectDragGestures(
                    onDragStart = { start ->
                        val touched = CornerPoint(start.x, start.y)
                        val cornersOnScreen = latestEdit.corners.mapped(photoFit::onScreen)
                        draggedCorner = cornersOnScreen.nearest(touched, reach)
                        finger = touched
                    },
                    onDragEnd = {
                        draggedCorner = null
                        finger = null
                    },
                    onDragCancel = {
                        draggedCorner = null
                        finger = null
                    },
                    onDrag = { change, _ ->
                        val corner = draggedCorner
                        if (corner != null) {
                            change.consume()
                            val touched = CornerPoint(change.position.x, change.position.y)
                            finger = touched
                            scannerController.moveCorner(corner, photoFit.inPhoto(touched))
                        }
                    },
                )
            },
        ) {
            drawPhoto(photo, photoFit)
            val cornersOnScreen = coverEdit.corners.mapped(photoFit::onScreen).points()
            drawEdges(cornersOnScreen)
            cornersOnScreen.forEachIndexed { index, corner -> drawHandle(corner, index == draggedCorner) }
            val corner = draggedCorner
            if (corner != null) {
                drawLoupe(photo, photoFit, coverEdit.corners.points()[corner])
            }
        }
    }

    private fun DrawScope.drawPhoto(photo: ImageBitmap, photoFit: PhotoFit) {
        drawImage(
            image = photo,
            dstOffset = IntOffset(photoFit.left.roundToInt(), photoFit.top.roundToInt()),
            dstSize = IntSize(photoFit.width.roundToInt(), photoFit.height.roundToInt()),
        )
    }

    private fun DrawScope.drawEdges(corners: List<CornerPoint>) {
        val edges = Path()
        edges.moveTo(corners[0].x, corners[0].y)
        corners.drop(1).forEach { corner -> edges.lineTo(corner.x, corner.y) }
        edges.close()
        drawPath(edges, homeAppColors.accent, style = Stroke(width = edgeWidth.toPx()))
    }

    private fun DrawScope.drawHandle(corner: CornerPoint, dragged: Boolean) {
        val center = Offset(corner.x, corner.y)
        val radius = handleRadius.toPx() * (if (dragged) 1.3f else 1f)
        drawCircle(Color.White.copy(alpha = 0.35f), radius, center)
        drawCircle(homeAppColors.accent, radius, center, style = Stroke(width = edgeWidth.toPx()))
    }

    private fun DrawScope.drawLoupe(photo: ImageBitmap, photoFit: PhotoFit, cornerOnPhoto: CornerPoint) {
        val radius = loupeRadius.toPx()
        val cornerOnScreen = photoFit.onScreen(cornerOnPhoto)
        val loupeOnLeft = cornerOnScreen.x > size.width / 2
        val margin = 8.dp.toPx()
        val loupeCenter = Offset(
            if (loupeOnLeft) radius + margin else size.width - radius - margin,
            loupeTop.toPx() + radius,
        )
        val zoom = photoFit.scale * loupeZoom
        val reachOnPhoto = radius / zoom
        val wantedLeft = cornerOnPhoto.x - reachOnPhoto
        val wantedTop = cornerOnPhoto.y - reachOnPhoto
        val shownLeft = wantedLeft.coerceIn(0f, photo.width.toFloat())
        val shownTop = wantedTop.coerceIn(0f, photo.height.toFloat())
        val shownRight = (cornerOnPhoto.x + reachOnPhoto).coerceIn(0f, photo.width.toFloat())
        val shownBottom = (cornerOnPhoto.y + reachOnPhoto).coerceIn(0f, photo.height.toFloat())
        val loupe = Path()
        loupe.addOval(Rect(loupeCenter, radius))
        clipPath(loupe) {
            drawRect(Color.Black, topLeft = Offset(loupeCenter.x - radius, loupeCenter.y - radius), size = Size(radius * 2, radius * 2))
            val shownWidth = (shownRight - shownLeft).roundToInt()
            val shownHeight = (shownBottom - shownTop).roundToInt()
            if (shownWidth > 0 && shownHeight > 0) {
                drawImage(
                    image = photo,
                    srcOffset = IntOffset(shownLeft.roundToInt(), shownTop.roundToInt()),
                    srcSize = IntSize(shownWidth, shownHeight),
                    dstOffset = IntOffset(
                        (loupeCenter.x - radius + (shownLeft - wantedLeft) * zoom).roundToInt(),
                        (loupeCenter.y - radius + (shownTop - wantedTop) * zoom).roundToInt(),
                    ),
                    dstSize = IntSize((shownWidth * zoom).roundToInt(), (shownHeight * zoom).roundToInt()),
                )
            }
        }
        val cross = 12.dp.toPx()
        drawCircle(Color.White, radius, loupeCenter, style = Stroke(width = edgeWidth.toPx()))
        drawLine(homeAppColors.accent, Offset(loupeCenter.x - cross, loupeCenter.y), Offset(loupeCenter.x + cross, loupeCenter.y), 2.dp.toPx())
        drawLine(homeAppColors.accent, Offset(loupeCenter.x, loupeCenter.y - cross), Offset(loupeCenter.x, loupeCenter.y + cross), 2.dp.toPx())
    }
}
