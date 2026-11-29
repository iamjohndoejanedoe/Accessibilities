package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.HarlequinesInverseEngine
import com.example.model.FacialConfigMode
import com.example.model.FacialMocapFrame
import com.example.model.PatternCategory
import com.example.theme.TerminalColors
import com.example.ui.canvas.FaceMocapCameraPanel
import com.example.viewmodel.MotionTraceUiState

@Composable
fun MotionTraceScreen(
    uiState: MotionTraceUiState,
    hasCameraPermission: Boolean,
    externalDisplayActive: Boolean,
    onRequestCameraPermission: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onSelectFacialMode: (FacialConfigMode) -> Unit,
    onToggleFaceCursorLink: () -> Unit,
    onFacialFrame: (FacialMocapFrame) -> Unit,
    onStartStroke: (Float, Float) -> Unit,
    onAppendStroke: (Float, Float) -> Unit,
    onEndStroke: () -> Unit,
    onClearTrace: () -> Unit,
    onToggleAutoTrace: () -> Unit,
    onToggleReferenceDisplayed: () -> Unit,
    onTeachPattern: (String, PatternCategory, String) -> Unit,
    onSelectTopology: (HarlequinesInverseEngine.ManifoldTopology) -> Unit,
    onUpdateInverseParams: (Float, Float, Float, Int) -> Unit,
    onRunInversePipeline: () -> Unit,
    modifier: Modifier = Modifier
) {
    var teachLabel by remember { mutableStateOf("SIGN:CUSTOM") }
    var teachCommand by remember { mutableStateOf("@syncsolve") }
    var teachCategory by remember { mutableStateOf(PatternCategory.SIGN_LANGUAGE) }
    val displayExcepted = uiState.isReferenceDisplayed || externalDisplayActive

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Auto-Tracing Macro + Handwriting & Sign-Language Canvas (with Display Exception Gate)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(
                    1.5.dp,
                    if (displayExcepted) TerminalColors.AmberNeon else TerminalColors.SkyNeon,
                    RoundedCornerShape(10.dp)
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AUTO-TRACE HANDWRITING & SIGN MACRO",
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalColors.SkyNeon
                    )
                    Text(
                        text = if (displayExcepted) {
                            "DISPLAY ACTIVE -> Auto-macro execution EXCEPTED (trace-only)"
                        } else if (uiState.autoTraceEnabled) {
                            "ARMED -> Recognized sign/glyph auto-dispatches bound macro"
                        } else {
                            "PAUSED -> Manual trace mode"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (displayExcepted) TerminalColors.AmberNeon else TerminalColors.EmeraldNeon
                    )
                }
                IconButton(
                    onClick = onClearTrace,
                    modifier = Modifier.size(48.dp).testTag("clear_trace_btn")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.cd_clear_trace), tint = TerminalColors.RoseNeon)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.autoTraceEnabled,
                    onClick = onToggleAutoTrace,
                    label = { Text(if (uiState.autoTraceEnabled) "Auto-Trace ON" else "Auto-Trace OFF", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_autotrace_btn")
                )
                FilterChip(
                    selected = uiState.isReferenceDisplayed,
                    onClick = onToggleReferenceDisplayed,
                    label = { Text(if (uiState.isReferenceDisplayed) "Hide Sign Display" else "Display Sign Guide", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_sign_display_btn")
                )
            }

            if (uiState.isReferenceDisplayed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalColors.AmberDeep.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .border(1.dp, TerminalColors.AmberNeon, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("SIGN REFERENCE DISPLAYED (AUTO-MACRO EXCEPTED)", style = MaterialTheme.typography.labelMedium, color = TerminalColors.AmberLight)
                    Text(
                        text = "SIGN:HELLO (Wave) -> @scanpath | SIGN:YES (Nod/Down) -> @syncsolve | SIGN:NO (Shake/Across) -> clear | SIGN:HELP (Lift) -> @julesaudit | MACRO:INFINITY -> @syncsolve | GLYPH:V -> @repoverify",
                        style = MaterialTheme.typography.bodySmall,
                        color = TerminalColors.TextPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
                    .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
                    .pointerInput(displayExcepted) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                onStartStroke((offset.x / size.width).coerceIn(0f, 1f), (offset.y / size.height).coerceIn(0f, 1f))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                onAppendStroke((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                            },
                            onDragEnd = { onEndStroke() },
                            onDragCancel = { onEndStroke() }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawLine(TerminalColors.SlateSubtle, Offset(0f, h / 2f), Offset(w, h / 2f), 1f)
                    drawLine(TerminalColors.SlateSubtle, Offset(w / 2f, 0f), Offset(w / 2f, h), 1f)

                    uiState.completedStrokes.forEach { stroke ->
                        if (stroke.size >= 2) {
                            val p = Path()
                            stroke.forEachIndexed { idx, pt ->
                                val ox = pt.x * w
                                val oy = pt.y * h
                                if (idx == 0) p.moveTo(ox, oy) else p.lineTo(ox, oy)
                            }
                            drawPath(p, color = TerminalColors.SkyNeon.copy(alpha = 0.55f), style = Stroke(4f, cap = StrokeCap.Round))
                        }
                    }

                    if (uiState.activeStroke.size >= 2) {
                        val p = Path()
                        uiState.activeStroke.forEachIndexed { idx, pt ->
                            val ox = pt.x * w
                            val oy = pt.y * h
                            if (idx == 0) p.moveTo(ox, oy) else p.lineTo(ox, oy)
                        }
                        drawPath(p, color = TerminalColors.RoseNeon, style = Stroke(5.5f, cap = StrokeCap.Round))
                    }

                    if (uiState.linkFaceCursorToTrace && uiState.facialFrame.faceDetected) {
                        val fx = uiState.facialFrame.noseAnchorNorm.x * w
                        val fy = uiState.facialFrame.noseAnchorNorm.y * h
                        drawCircle(TerminalColors.EmeraldNeon, radius = 8f, center = Offset(fx, fy))
                    }
                }

                Text(
                    text = "Write letter, trace sign gesture, or link facial nose mocap",
                    style = MaterialTheme.typography.labelSmall,
                    color = TerminalColors.TextMuted,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                )
            }

            uiState.lastMatch?.let { match ->
                Text(
                    text = "Matched ${match.matchedLabel} (${(match.similarityScore * 100).toInt()}%) · ${
                        if (match.autoMacroExecuted) "Dispatched '${match.boundCommand}'"
                        else if (match.exceptedBecauseDisplayed) "Suppressed (Displayed)"
                        else "Below threshold"
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (match.autoMacroExecuted) TerminalColors.EmeraldNeon else TerminalColors.AmberNeon
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = teachLabel, onValueChange = { teachLabel = it }, label = { Text("Pattern Label") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = teachCommand, onValueChange = { teachCommand = it }, label = { Text("Macro Cmd") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatternCategory.entries.forEach { cat ->
                    FilterChip(selected = teachCategory == cat, onClick = { teachCategory = cat }, label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.heightIn(min = 48.dp))
                }
                Button(
                    onClick = { onTeachPattern(teachLabel, teachCategory, teachCommand) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("teach_pattern_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.EmeraldDeep)
                ) {
                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Learn (${uiState.prototypes.size})", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 2. Facial Recognition Configuration & Mocap Points
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(1.dp, TerminalColors.PurpleNeon.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("FACIAL MOCAP POINTS & CONFIG", style = MaterialTheme.typography.titleSmall, color = TerminalColors.PurpleLight)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = { if (!hasCameraPermission) onRequestCameraPermission() else onToggleCamera() },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("mocap_camera_btn")
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = stringResource(R.string.cd_toggle_camera), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (uiState.cameraEnabled && hasCameraPermission) "Stop Cam" else "Enable Cam", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onFlipCamera, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch front/rear camera", tint = TerminalColors.SkyNeon)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FacialConfigMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.facialConfigMode == mode,
                        onClick = { onSelectFacialMode(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            FilterChip(
                selected = uiState.linkFaceCursorToTrace,
                onClick = onToggleFaceCursorLink,
                label = { Text("Drive Auto-Trace from Facial Nose Anchor", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.heightIn(min = 48.dp)
            )

            FaceMocapCameraPanel(
                cameraEnabled = uiState.cameraEnabled,
                hasCameraPermission = hasCameraPermission,
                isFrontCamera = uiState.isFrontCamera,
                configMode = uiState.facialConfigMode,
                facialFrame = uiState.facialFrame,
                onFrameAnalyzed = onFacialFrame,
                modifier = Modifier.fillMaxWidth().height(220.dp)
            )
        }

        // 3. On-Screen 4-Stage Inverse Pipeline Display (Reed-Solomon/sha256d, Kinematics/Lorentz, Manifold, Koopman K^+)
        val inv = uiState.inverseDisplay
        val km = uiState.koopmanMetrics
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(1.5.dp, TerminalColors.EmeraldNeon.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ON-SCREEN 4-STAGE INVERSE PIPELINE", style = MaterialTheme.typography.titleSmall, color = TerminalColors.EmeraldNeon)
                FilledTonalButton(onClick = onRunInversePipeline, modifier = Modifier.heightIn(min = 48.dp).testTag("run_inverse_pipeline_btn")) {
                    Text("Recompute", style = MaterialTheme.typography.labelSmall)
                }
            }

            // Stage 1: Reed-Solomon & Double-SHA256
            InverseStageCard(
                title = "1. REED-SOLOMON PARITY & SHA-256D PROVENANCE",
                accent = TerminalColors.SkyNeon,
                lines = listOf(
                    "Stripped Parity: ${inv.rsParityStrippedBytes}B -> Canonical Payload: ${inv.payloadBytesLength}B",
                    "SHA-256d Digest: ${inv.sha256dDigestHex.take(36)}...",
                    "Verification Status: ${if (inv.provenanceVerified) "VERIFIED (DOUBLE-SHA256 MATCH)" else "MISMATCH"}"
                )
            )

            // Stage 2: Kinematic & Relativistic Deconstruction
            InverseStageCard(
                title = "2. KINEMATIC & RELATIVISTIC (InverseMetricSpaceTimeEngine)",
                accent = TerminalColors.AmberNeon,
                lines = listOf(
                    "p_{k-1} = (${inv.recoveredPosPrev.first}, ${inv.recoveredPosPrev.second}, ${inv.recoveredPosPrev.third})",
                    "v_{k-1} = (${inv.recoveredVelPrev.first}, ${inv.recoveredVelPrev.second}, ${inv.recoveredVelPrev.third}) | a_{k-1} = (${inv.recoveredAccPrev.first}, ${inv.recoveredAccPrev.second}, ${inv.recoveredAccPrev.third})",
                    "Lorentz γ=${String.format("%.2f", uiState.lorentzGamma)} -> v = c*sqrt(1-1/γ²) = ${inv.recoveredVelocityMps} (β=${inv.lorentzBeta})"
                )
            )

            // Stage 3: Manifold Phase Recovery
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HarlequinesInverseEngine.ManifoldTopology.entries.forEach { topo ->
                    FilterChip(
                        selected = uiState.manifoldTopology == topo,
                        onClick = { onSelectTopology(topo) },
                        label = { Text(topo.name, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            InverseStageCard(
                title = "3. MANIFOLD PHASE RECOVERY (InverseManifoldKernel)",
                accent = TerminalColors.PurpleLight,
                lines = listOf(
                    "Topology: ${inv.topology.name} | Stripped φ_ext=${String.format("%.2f", uiState.phiExternal)} rad, hScale=${String.format("%.2f", uiState.hScale)}",
                    "Recovered Generator Angles: θ = ${inv.recoveredThetaRad} rad | φ = ${inv.recoveredPhiRad} rad",
                    "Residual Vertical Lift (y / hScale): ${inv.residualVerticalLift}"
                )
            )

            // Stage 4: Backward Spectral Propagation (InverseKoopmanEstimator)
            InverseStageCard(
                title = "4. BACKWARD SPECTRAL PROPAGATION (InverseKoopmanEstimator)",
                accent = TerminalColors.RoseNeon,
                lines = listOf(
                    "K^+ = (K^T K + λI)^-1 K^+ Diag: ${inv.koopmanPseudoInvDiagonal} (Window=${km.sampleWindowSize}/20)",
                    "Backward Step ψ_t = K^+ ψ_{t+1}: ${inv.koopmanPsiPrev}",
                    "Forward Err: ${km.forwardPredictionError} | Backward K^+ Residual: ${km.backwardInverseResidual}"
                )
            )

            Text("Interactive Inverse Parameters: γ=${String.format("%.2f", uiState.lorentzGamma)} · φ_ext=${String.format("%.2f", uiState.phiExternal)} · hScale=${String.format("%.2f", uiState.hScale)}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
            Slider(
                value = uiState.lorentzGamma,
                onValueChange = { onUpdateInverseParams(uiState.phiExternal, uiState.hScale, it, uiState.rsParityBytes) },
                valueRange = 1.0f..3.5f
            )
            Slider(
                value = uiState.phiExternal,
                onValueChange = { onUpdateInverseParams(it, uiState.hScale, uiState.lorentzGamma, uiState.rsParityBytes) },
                valueRange = 0f..3.14f
            )
        }
    }
}

@Composable
private fun InverseStageCard(
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    lines: List<String>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = accent)
        lines.forEach { line ->
            Text(line, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
        }
    }
}
