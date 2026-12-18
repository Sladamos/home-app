package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sladamos.scanner.HomeAppColors

class BottomSheet(private val homeAppColors: HomeAppColors) {

    private val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    private val wholeScreen = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)

    @Composable
    fun Content(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
        Dialog(onDismissRequest = onClose, properties = wholeScreen) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .pointerInput(onClose) { detectTapGestures { onClose() } }
                    .statusBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .background(homeAppColors.raisedSurface, sheetShape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
            }
        }
    }
}
