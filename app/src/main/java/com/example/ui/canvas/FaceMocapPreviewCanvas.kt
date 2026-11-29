package com.example.ui.canvas

import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.FacialConfigMode
import com.example.model.FacialMocapFrame
import com.example.platform.FaceMocapAnalyzer
import com.example.theme.TerminalColors
import java.util.concurrent.Executors

@Composable
fun FaceMocapCameraPanel(
    cameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    isFrontCamera: Boolean,
    configMode: FacialConfigMode,
    facialFrame: FacialMocapFrame,
    onFrameAnalyzed: (FacialMocapFrame) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestFront by rememberUpdatedState(isFrontCamera)
    val latestMode by rememberUpdatedState(configMode)
    val latestCallback by rememberUpdatedState(onFrameAnalyzed)

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val faceAnalyzer = remember {
        FaceMocapAnalyzer(
            isFrontCamera = { latestFront },
            getConfigMode = { latestMode },
            onFrame = { frame -> latestCallback(frame) }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            faceAnalyzer.close()
            analyzerExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalColors.ObsidianVoid)
            .border(
                1.5.dp,
                if (facialFrame.faceDetected) TerminalColors.EmeraldNeon else TerminalColors.SlateBorder,
                RoundedCornerShape(10.dp)
            )
    ) {
        if (cameraEnabled && hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            LaunchedEffect(isFrontCamera, cameraEnabled) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    runCatching {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also {
                                it.setAnalyzer(analyzerExecutor) { imageProxy ->
                                    faceAnalyzer.analyze(imageProxy)
                                }
                            }
                        val selector = if (isFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    }
                }, ContextCompat.getMainExecutor(context))
            }

            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = if (!hasCameraPermission) {
                    "Camera permission required for live ML Kit facial mocap points."
                } else {
                    "Facial Mocap standby. Tap Enable Camera to track 133 facial points & non-manual sign markers."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TerminalColors.TextMuted,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
            )
        }

        // Facial Landmark & Contour Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!facialFrame.faceDetected) return@Canvas
            val w = size.width
            val h = size.height

            facialFrame.contours.forEachIndexed { idx, group ->
                if (group.points.isEmpty()) return@forEachIndexed
                val color = when {
                    group.name.contains("LIP") -> TerminalColors.RoseNeon
                    group.name.contains("BROW") -> TerminalColors.AmberNeon
                    group.name.contains("EYE") -> TerminalColors.EmeraldNeon
                    group.name.contains("NOSE") -> TerminalColors.PurpleLight
                    else -> TerminalColors.SkyNeon
                }
                val path = Path()
                group.points.forEachIndexed { pIdx, pt ->
                    val sx = pt.x * w
                    val sy = pt.y * h
                    if (pIdx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                    drawCircle(color, radius = 2.6f, center = Offset(sx, sy))
                }
                drawPath(path, color = color.copy(alpha = 0.65f), style = Stroke(width = 1.6f))
            }

            facialFrame.landmarks.forEach { (_, pt) ->
                val sx = pt.x * w
                val sy = pt.y * h
                drawCircle(TerminalColors.WhitePure, radius = 4.5f, center = Offset(sx, sy))
                drawCircle(TerminalColors.RoseNeon, radius = 8f, center = Offset(sx, sy), style = Stroke(1.3f))
            }

            // Nose Anchor Mocap Reticle
            val ax = facialFrame.noseAnchorNorm.x * w
            val ay = facialFrame.noseAnchorNorm.y * h
            drawLine(TerminalColors.SkyNeon, Offset(ax - 14f, ay), Offset(ax + 14f, ay), 1.8f)
            drawLine(TerminalColors.SkyNeon, Offset(ax, ay - 14f), Offset(ax, ay + 14f), 1.8f)
        }

        // Telemetry Status Pill
        Text(
            text = if (facialFrame.faceDetected) {
                "${facialFrame.nonManualMarker} · ${facialFrame.totalPointCount} pts · P:${facialFrame.pitchDeg.toInt()}° Y:${facialFrame.yawDeg.toInt()}°"
            } else {
                "CFG: ${configMode.label}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (facialFrame.faceDetected) TerminalColors.EmeraldNeon else TerminalColors.SkyNeon,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .background(TerminalColors.ObsidianVoid.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
