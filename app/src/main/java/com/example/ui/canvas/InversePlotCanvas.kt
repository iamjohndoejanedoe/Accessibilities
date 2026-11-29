package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.InverseFunctionResult
import com.example.theme.TerminalColors

@Composable
fun InversePlotCanvas(
    result: InverseFunctionResult,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
            .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val scale = minOf(w, h) / 14f

        // Coordinate axes
        drawLine(TerminalColors.SlateBorder, Offset(0f, cy), Offset(w, cy), 1.2f)
        drawLine(TerminalColors.SlateBorder, Offset(cx, 0f), Offset(cx, h), 1.2f)

        // Identity reflection axis y = x (dashed)
        drawLine(
            color = TerminalColors.TextDim,
            start = Offset(cx - 7f * scale, cy + 7f * scale),
            end = Offset(cx + 7f * scale, cy - 7f * scale),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
        )

        fun mapPt(pt: Pair<Float, Float>): Offset =
            Offset(cx + pt.first * scale, cy - pt.second * scale)

        // Original f(x) curve in Sky Neon
        if (result.samplePointsOriginal.size >= 2) {
            val origPath = Path()
            result.samplePointsOriginal.forEachIndexed { idx, pt ->
                val o = mapPt(pt)
                if (idx == 0) origPath.moveTo(o.x, o.y) else origPath.lineTo(o.x, o.y)
            }
            drawPath(origPath, color = TerminalColors.SkyNeon, style = Stroke(width = 3f))
        }

        // Inverse f^-1(y) curve in Rose Neon
        if (result.samplePointsInverse.size >= 2) {
            val invPath = Path()
            result.samplePointsInverse.forEachIndexed { idx, pt ->
                val o = mapPt(pt)
                if (idx == 0) invPath.moveTo(o.x, o.y) else invPath.lineTo(o.x, o.y)
            }
            drawPath(invPath, color = TerminalColors.RoseNeon, style = Stroke(width = 3f))
        }
    }
}
