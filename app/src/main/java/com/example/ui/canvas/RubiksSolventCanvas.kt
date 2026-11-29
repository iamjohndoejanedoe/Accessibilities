package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SparsebundleBandNode
import com.example.theme.TerminalColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class ProjectedBand(
    val node: SparsebundleBandNode,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val radius: Float
)

@Composable
fun RubiksSolventCanvas(
    nodes: List<SparsebundleBandNode>,
    isPlaying: Boolean,
    zeroMotion: Boolean,
    scaleCoeff: Float,
    rotationX: Float,
    rotationY: Float,
    onDragRotate: (Float, Float) -> Unit,
    onScaleChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onRunInversePrime: () -> Unit,
    onSelectNode: (SparsebundleBandNode) -> Unit,
    modifier: Modifier = Modifier
) {
    var autoAngle by remember { mutableFloatStateOf(0f) }
    var projectedCache by remember { mutableStateOf<List<ProjectedBand>>(emptyList()) }

    LaunchedEffect(isPlaying, zeroMotion) {
        while (isPlaying && !zeroMotion) {
            delay(32L)
            autoAngle = (autoAngle + 0.015f) % 6.28318f
        }
    }

    Column(
        modifier = modifier
            .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
            .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "CENTER AI STORAGE DB // 26 BANDS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TerminalColors.SkyNeon
                )
                Text(
                    text = "0.0.0.0 Origin · 8MB Sparsebundle Topology",
                    style = MaterialTheme.typography.labelSmall,
                    color = TerminalColors.TextMuted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("rubik_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause_solvent),
                        tint = TerminalColors.EmeraldNeon
                    )
                }
                FilledTonalButton(
                    onClick = onRunInversePrime,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rubik_inverse_prime_btn"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = TerminalColors.RoseDeep,
                        contentColor = TerminalColors.TextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Inverse", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .padding(vertical = 6.dp)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
                .border(1.dp, TerminalColors.SlateSubtle, RoundedCornerShape(8.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDragRotate(dragAmount.x, dragAmount.y)
                    }
                }
                .pointerInput(nodes) {
                    detectTapGestures { tapOffset ->
                        val hit = projectedCache
                            .sortedByDescending { it.sz }
                            .firstOrNull { hypot((tapOffset.x - it.sx).toDouble(), (tapOffset.y - it.sy).toDouble()) <= it.radius * 2.2 }
                        if (hit != null) {
                            onSelectNode(hit.node)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val spread = minOf(size.width, size.height) * 0.25f * scaleCoeff
                val rx = rotationX
                val ry = rotationY + autoAngle
                val cosY = cos(ry)
                val sinY = sin(ry)
                val cosX = cos(rx)
                val sinX = sin(rx)

                // Center 0.0.0.0 Crosshair
                drawLine(TerminalColors.SkyNeon.copy(alpha = 0.25f), Offset(cx - 40f, cy), Offset(cx + 40f, cy), strokeWidth = 1.5f)
                drawLine(TerminalColors.SkyNeon.copy(alpha = 0.25f), Offset(cx, cy - 40f), Offset(cx, cy + 40f), strokeWidth = 1.5f)
                drawCircle(TerminalColors.WhitePure.copy(alpha = 0.7f), radius = 4.5f, center = Offset(cx, cy))

                val projected = nodes.map { node ->
                    val fx = node.gx.toFloat()
                    val fy = node.gy.toFloat()
                    val fz = node.gz.toFloat()
                    val x1 = fx * cosY - fz * sinY
                    val z1 = fx * sinY + fz * cosY
                    val y2 = fy * cosX - z1 * sinX
                    val z2 = fy * sinX + z1 * cosX
                    val depth = (z2 + 4.5f).coerceAtLeast(1.2f)
                    val perspective = 4.5f / depth
                    val sx = cx + x1 * spread * perspective
                    val sy = cy + y2 * spread * perspective
                    ProjectedBand(node, sx, sy, z2, (7.5f * perspective).coerceIn(4f, 14f))
                }.sortedBy { it.sz }

                projectedCache = projected

                // Lattice chords linking adjacent grid points
                for (i in projected.indices) {
                    val a = projected[i]
                    for (j in i + 1 until projected.size) {
                        val b = projected[j]
                        val manhattan = kotlin.math.abs(a.node.gx - b.node.gx) +
                            kotlin.math.abs(a.node.gy - b.node.gy) +
                            kotlin.math.abs(a.node.gz - b.node.gz)
                        if (manhattan == 1) {
                            drawLine(
                                color = TerminalColors.SkyNeon.copy(alpha = 0.16f),
                                start = Offset(a.sx, a.sy),
                                end = Offset(b.sx, b.sy),
                                strokeWidth = 1.1f
                            )
                        }
                    }
                }

                // Draw 26 Sparsebundle Nodes
                projected.forEach { p ->
                    val nodeColor = when (p.node.status) {
                        "INVERSE_LOCKED" -> TerminalColors.RoseNeon
                        "PRIMED_388K" -> TerminalColors.AmberNeon
                        else -> Color.hsv(p.node.hue, 0.8f, 0.95f)
                    }
                    drawCircle(
                        color = nodeColor.copy(alpha = 0.28f),
                        radius = p.radius * 1.7f,
                        center = Offset(p.sx, p.sy)
                    )
                    drawCircle(
                        color = nodeColor,
                        radius = p.radius,
                        center = Offset(p.sx, p.sy)
                    )
                    drawCircle(
                        color = TerminalColors.WhitePure.copy(alpha = 0.75f),
                        radius = p.radius,
                        center = Offset(p.sx, p.sy),
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            Text(
                text = "Tap node to inspect 8MB band · Drag to rotate",
                style = MaterialTheme.typography.labelSmall,
                color = TerminalColors.TextMuted,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "v=k*(1/s): ${String.format("%.2f", scaleCoeff)}x",
                style = MaterialTheme.typography.labelSmall,
                color = TerminalColors.TextSecondary
            )
            Slider(
                value = scaleCoeff,
                onValueChange = onScaleChange,
                valueRange = 0.5f..2.0f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("rubik_scale_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = TerminalColors.SkyNeon,
                    activeTrackColor = TerminalColors.SkyNeon
                )
            )
        }
    }
}
