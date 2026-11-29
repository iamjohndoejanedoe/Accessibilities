package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.theme.TerminalColors
import kotlinx.coroutines.delay

@Composable
fun WebGLScreensaverOverlay(
    zeroMotion: Boolean,
    telemetryHue: Float,
    rotationX: Float,
    rotationY: Float,
    onDragRotate: (Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    var autoRot by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(zeroMotion) {
        while (!zeroMotion) {
            delay(28L)
            autoRot = (autoRot + 0.012f) % 6.28318f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TerminalColors.ObsidianVoid.copy(alpha = 0.97f))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragRotate(dragAmount.x, dragAmount.y)
                }
            }
            .systemBarsPadding()
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val accent = androidx.compose.ui.graphics.Color.hsv(telemetryHue.mod(360f), 0.85f, 0.96f)
            drawSixAxisSierpinski(
                cx = size.width / 2f,
                cy = size.height / 2f,
                minDim = minOf(size.width, size.height) * 0.95f,
                rotationX = rotationX + autoRot * 0.5f,
                rotationY = rotationY + autoRot,
                accent = accent
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "6-AXIS SIERPINSKI FRACTAL SCREENSAVER",
                style = MaterialTheme.typography.titleMedium,
                color = TerminalColors.SkyNeon
            )
            Text(
                text = "Drag anywhere to orbit 6-axis geometry",
                style = MaterialTheme.typography.bodySmall,
                color = TerminalColors.TextMuted
            )
        }

        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .heightIn(min = 48.dp)
                .testTag("dismiss_screensaver_btn"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TerminalColors.TextPrimary)
        ) {
            Text("Exit Fractal Screensaver")
        }
    }
}
