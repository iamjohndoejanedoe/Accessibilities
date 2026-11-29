package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.model.ForestMode
import com.example.theme.TerminalColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private data class SephirotNode(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val color: Color,
    val isHidden: Boolean = false
)

private val SEPHIROT_NODES = listOf(
    SephirotNode(1, 0f, -3.2f, 0f, 15f, Color.White),
    SephirotNode(2, 1.55f, -2.35f, 0.45f, 12.5f, Color(0xFF7DD3FC)),
    SephirotNode(3, -1.55f, -2.35f, -0.45f, 12.5f, Color(0xFFF43F5E)),
    SephirotNode(11, 0f, -1.55f, 0f, 9f, Color(0xFFA855F7), isHidden = true),
    SephirotNode(4, 1.6f, -0.5f, 0.35f, 12f, Color(0xFF38BDF8)),
    SephirotNode(5, -1.6f, -0.5f, -0.35f, 12f, Color(0xFFEF4444)),
    SephirotNode(6, 0f, 0.35f, 0f, 16f, Color(0xFFFBBF24)),
    SephirotNode(7, 1.55f, 1.45f, 0.25f, 11.5f, Color(0xFF10B981)),
    SephirotNode(8, -1.55f, 1.45f, -0.25f, 11.5f, Color(0xFFF97316)),
    SephirotNode(9, 0f, 2.3f, 0f, 13f, Color(0xFFC084FC)),
    SephirotNode(10, 0f, 3.4f, 0f, 14.5f, Color(0xFFE2E8F0))
)

private val SEPHIROT_PATHS = listOf(
    1 to 2, 1 to 3, 1 to 6, 1 to 11,
    2 to 3, 2 to 4, 2 to 6, 2 to 11,
    3 to 5, 3 to 6, 3 to 11,
    4 to 5, 4 to 6, 4 to 7,
    5 to 6, 5 to 8,
    6 to 7, 6 to 8, 6 to 9, 6 to 11,
    7 to 8, 7 to 9, 7 to 10,
    8 to 9, 8 to 10,
    9 to 10
)

@Composable
fun MerkleForestCanvas(
    mode: ForestMode,
    zeroMotion: Boolean,
    voidActive: Boolean,
    isHalvedSplit: Boolean,
    telemetryHue: Float,
    scale: Float,
    showReticle: Boolean,
    rotationX: Float,
    rotationY: Float,
    onDragRotate: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var timePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(zeroMotion, voidActive) {
        while (!zeroMotion && !voidActive) {
            delay(30L)
            timePhase = (timePhase + 0.025f) % 62.8318f
        }
    }

    Box(
        modifier = modifier
            .background(TerminalColors.ObsidianVoid, RoundedCornerShape(10.dp))
            .border(
                1.dp,
                if (voidActive) TerminalColors.RoseNeon else TerminalColors.SlateBorder,
                RoundedCornerShape(10.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragRotate(dragAmount.x, dragAmount.y)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = minOf(size.width, size.height) * scale
            val primaryColor = Color.hsv(telemetryHue.mod(360f), 0.85f, 0.96f)

            if (showReticle) {
                drawLine(TerminalColors.SkyNeon.copy(alpha = 0.2f), Offset(cx - 28f, cy), Offset(cx + 28f, cy), 1f)
                drawLine(TerminalColors.SkyNeon.copy(alpha = 0.2f), Offset(cx, cy - 28f), Offset(cx, cy + 28f), 1f)
                drawCircle(TerminalColors.WhitePure.copy(alpha = 0.6f), radius = 3.5f, center = Offset(cx, cy))
            }

            when (mode) {
                ForestMode.ROLLING -> drawRollingForest(cx, cy, minDim, timePhase, primaryColor, isHalvedSplit)
                ForestMode.GEODESIC -> draw4DGeodesicTree(cx, cy, minDim, timePhase, primaryColor)
                ForestMode.SIERPINSKI -> drawSixAxisSierpinski(cx, cy, minDim, rotationX, rotationY, primaryColor)
                ForestMode.SEPHIROTH -> drawSephirothLattice(cx, cy, minDim, rotationX, rotationY, timePhase)
            }
        }

        Text(
            text = if (voidActive) "void(0.0.0.0) FROZEN" else "${mode.label} · Drag to orbit",
            style = MaterialTheme.typography.labelSmall,
            color = if (voidActive) TerminalColors.RoseNeon else TerminalColors.TextMuted,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        )
    }
}

private fun DrawScope.drawRollingForest(
    cx: Float,
    cy: Float,
    minDim: Float,
    phase: Float,
    accent: Color,
    isHalvedSplit: Boolean
) {
    val rings = 4
    for (r in 1..rings) {
        drawCircle(
            color = TerminalColors.SkyNeon.copy(alpha = 0.14f),
            radius = minDim * (0.11f * r),
            center = Offset(cx, cy),
            style = Stroke(width = 1f)
        )
    }
    val nodeCount = if (isHalvedSplit) 26 else 52
    val pts = (0 until nodeCount).map { i ->
        val angle = (i.toFloat() / nodeCount) * 6.28318f + phase * (if (i % 2 == 0) 0.35f else -0.25f)
        val radius = minDim * (0.14f + (i % 4) * 0.085f)
        Offset(cx + cos(angle) * radius, cy + sin(angle) * radius)
    }
    for (i in pts.indices) {
        val next = pts[(i + 7) % pts.size]
        drawLine(accent.copy(alpha = 0.22f), pts[i], next, strokeWidth = 1f)
        val c = if (i % 3 == 0) TerminalColors.SkyNeon else if (i % 3 == 1) accent else TerminalColors.EmeraldNeon
        drawCircle(c, radius = 3.8f, center = pts[i])
    }
}

private fun DrawScope.draw4DGeodesicTree(
    cx: Float,
    cy: Float,
    minDim: Float,
    phase: Float,
    accent: Color
) {
    val corners = listOf(Offset(0f, 0f), Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height))
    corners.forEach { corner ->
        drawLine(TerminalColors.PurpleNeon.copy(alpha = 0.16f), corner, Offset(cx, cy), strokeWidth = 1f)
    }
    fun branch(x: Float, y: Float, len: Float, angle: Float, depth: Int) {
        if (depth <= 0) return
        val nx = x + cos(angle) * len
        val ny = y + sin(angle) * len
        drawLine(
            color = if (depth % 2 == 0) TerminalColors.SkyNeon else accent,
            start = Offset(x, y),
            end = Offset(nx, ny),
            strokeWidth = depth * 0.9f
        )
        drawCircle(TerminalColors.WhitePure, radius = 2.5f, center = Offset(nx, ny))
        val spread = 0.42f + 0.08f * sin(phase)
        branch(nx, ny, len * 0.72f, angle - spread, depth - 1)
        branch(nx, ny, len * 0.72f, angle + spread, depth - 1)
    }
    for (trunk in 0 until 4) {
        val baseAngle = trunk * 1.5708f + phase * 0.2f
        branch(cx, cy, minDim * 0.18f, baseAngle, 4)
    }
}

fun DrawScope.drawSixAxisSierpinski(
    cx: Float,
    cy: Float,
    minDim: Float,
    rotationX: Float,
    rotationY: Float,
    accent: Color
) {
    val half = minDim * 0.27f
    val cosY = cos(rotationY)
    val sinY = sin(rotationY)
    val cosX = cos(rotationX)
    val sinX = sin(rotationX)

    fun proj(x: Float, y: Float, z: Float): Offset {
        val x1 = x * cosY - z * sinY
        val z1 = x * sinY + z * cosY
        val y2 = y * cosX - z1 * sinX
        val z2 = y * sinX + z1 * cosX
        val p = 3.6f / (z2 + 3.6f).coerceAtLeast(1.2f)
        return Offset(cx + x1 * half * p, cy + y2 * half * p)
    }

    val verts = listOf(
        floatArrayOf(-1f, -1f, -1f), floatArrayOf(1f, -1f, -1f),
        floatArrayOf(1f, 1f, -1f), floatArrayOf(-1f, 1f, -1f),
        floatArrayOf(-1f, -1f, 1f), floatArrayOf(1f, -1f, 1f),
        floatArrayOf(1f, 1f, 1f), floatArrayOf(-1f, 1f, 1f)
    ).map { proj(it[0], it[1], it[2]) }

    val edges = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    edges.forEach { (a, b) ->
        drawLine(TerminalColors.SkyNeon.copy(alpha = 0.85f), verts[a], verts[b], strokeWidth = 2f)
    }

    // Inner octahedral axes
    val axisPts = listOf(
        proj(-1f, 0f, 0f), proj(1f, 0f, 0f),
        proj(0f, -1f, 0f), proj(0f, 1f, 0f),
        proj(0f, 0f, -1f), proj(0f, 0f, 1f)
    )
    for (i in axisPts.indices step 2) {
        drawLine(accent.copy(alpha = 0.7f), axisPts[i], axisPts[i + 1], strokeWidth = 1.5f)
    }
    for (i in 0 until 2) {
        for (j in 2 until 4) {
            for (k in 4 until 6) {
                drawLine(TerminalColors.EmeraldNeon.copy(alpha = 0.35f), axisPts[i], axisPts[j], 1.2f)
                drawLine(TerminalColors.RoseNeon.copy(alpha = 0.35f), axisPts[j], axisPts[k], 1.2f)
                drawLine(TerminalColors.PurpleLight.copy(alpha = 0.35f), axisPts[i], axisPts[k], 1.2f)
            }
        }
    }
    axisPts.forEach { drawCircle(TerminalColors.WhitePure, radius = 3.5f, center = it) }
}

private fun DrawScope.drawSephirothLattice(
    cx: Float,
    cy: Float,
    minDim: Float,
    rotationX: Float,
    rotationY: Float,
    phase: Float
) {
    val scaleFactor = minDim / 8.5f
    val cosY = cos(rotationY * 0.6f)
    val sinY = sin(rotationY * 0.6f)
    val cosX = cos(rotationX * 0.4f)
    val sinX = sin(rotationX * 0.4f)

    data class ProjSeph(val node: SephirotNode, val pos: Offset, val pz: Float)

    val projected = SEPHIROT_NODES.associate { s ->
        val x1 = s.x * cosY - s.z * sinY
        val z1 = s.x * sinY + s.z * cosY
        val y2 = s.y * cosX - z1 * sinX
        val z2 = s.y * sinX + z1 * cosX
        val p = 9.0f / (z2 + 9.0f).coerceAtLeast(2.0f)
        s.id to ProjSeph(s, Offset(cx + x1 * scaleFactor * p, cy + y2 * scaleFactor * p), z2)
    }

    // 22 Paths
    SEPHIROT_PATHS.forEachIndexed { idx, (aId, bId) ->
        val a = projected[aId] ?: return@forEachIndexed
        val b = projected[bId] ?: return@forEachIndexed
        val isDaat = aId == 11 || bId == 11
        drawLine(
            color = if (isDaat) TerminalColors.PurpleNeon.copy(alpha = 0.4f) else a.node.color.copy(alpha = 0.45f),
            start = a.pos,
            end = b.pos,
            strokeWidth = if (isDaat) 1.2f else 2f,
            pathEffect = if (isDaat) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
        )
        // Traveling photon pulse
        val t = ((phase * 0.15f + idx * 0.17f) % 1f)
        val px = a.pos.x + (b.pos.x - a.pos.x) * t
        val py = a.pos.y + (b.pos.y - a.pos.y) * t
        drawCircle(TerminalColors.WhitePure, radius = 2.4f, center = Offset(px, py))
    }

    // 10 Sephirot + Da'at spheres
    projected.values.sortedBy { it.pz }.forEach { item ->
        val r = (item.node.radius * (minDim / 340f)).coerceIn(5f, 18f)
        drawCircle(item.node.color.copy(alpha = 0.24f), radius = r * 1.9f, center = item.pos)
        drawCircle(item.node.color, radius = r, center = item.pos)
        drawCircle(TerminalColors.WhitePure.copy(alpha = 0.7f), radius = r, center = item.pos, style = Stroke(1.3f))
    }
}
