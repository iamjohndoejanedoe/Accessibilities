package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.theme.TerminalColors
import com.example.ui.canvas.RubiksSolventCanvas
import com.example.ui.components.DocumentDwellCard
import com.example.ui.components.TerminalPaneCard

@Composable
fun TripaneScreen(
    state: WorkstationState,
    logs: Map<TerminalPaneId, List<TerminalLog>>,
    sparseNodes: List<SparsebundleBandNode>,
    isListeningVoice: Boolean,
    voiceTranscript: String,
    lastVoiceParsed: VoiceParsedResult?,
    onSelectLayout: (TripaneLayoutMode) -> Unit,
    onSelectCompactPane: (TerminalPaneId) -> Unit,
    onExecuteCommand: (TerminalPaneId, String) -> Unit,
    onToggleVoiceMic: () -> Unit,
    onToggleVoiceAutoRun: () -> Unit,
    onOpenMacroVfs: () -> Unit,
    onOpenVision: () -> Unit,
    onToggleDwellVisible: () -> Unit,
    onToggleDwellLocked: () -> Unit,
    onDragRotateRubik: (Float, Float) -> Unit,
    onRubikScaleChange: (Float) -> Unit,
    onToggleRubikPlay: () -> Unit,
    onRunInversePrime: () -> Unit,
    onSelectSparseNode: (SparsebundleBandNode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tripane Control Bar (Layout + Voice + Macros + Vision)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TripaneLayoutMode.entries.forEach { layout ->
                    FilterChip(
                        selected = state.tripaneLayout == layout,
                        onClick = { onSelectLayout(layout) },
                        label = { Text(layout.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onToggleVoiceMic,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("voice_mic_btn"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isListeningVoice) TerminalColors.RoseDeep else TerminalColors.SkyDeep,
                        contentColor = TerminalColors.TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isListeningVoice) Icons.Default.Mic else Icons.Default.MicNone,
                        contentDescription = stringResource(R.string.cd_voice_mic),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isListeningVoice) "Listening..." else "Speech CLI", style = MaterialTheme.typography.labelSmall)
                }

                FilterChip(
                    selected = state.voiceAutoRun,
                    onClick = onToggleVoiceAutoRun,
                    label = { Text(if (state.voiceAutoRun) "Auto-Run" else "Stage", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                OutlinedButton(
                    onClick = onOpenMacroVfs,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_macro_vfs_btn")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.cd_macro_vfs), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Macros/VFS", style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = onOpenVision,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_vision_btn")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = stringResource(R.string.cd_vision_scan), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vision Scan", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (voiceTranscript.isNotBlank() || lastVoiceParsed != null) {
                Text(
                    text = "Voice: \"${voiceTranscript.ifBlank { lastVoiceParsed?.rawTranscript.orEmpty() }}\" -> ${lastVoiceParsed?.command.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalColors.EmeraldNeon
                )
            }
        }

        if (state.dwellVisible || state.dwellLocked) {
            DocumentDwellCard(
                isLocked = state.dwellLocked,
                runtimeToken = state.runtimeToken,
                onToggleLock = onToggleDwellLocked,
                onDismiss = onToggleDwellVisible
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 720.dp
            when (state.tripaneLayout) {
                TripaneLayoutMode.CENTER_FOCUS -> {
                    RubiksSolventCanvas(
                        nodes = sparseNodes,
                        isPlaying = state.rubikPlaying,
                        zeroMotion = state.zeroMotion,
                        scaleCoeff = state.rubikScaleCoeff,
                        rotationX = state.rotationX,
                        rotationY = state.rotationY,
                        onDragRotate = onDragRotateRubik,
                        onScaleChange = onRubikScaleChange,
                        onTogglePlay = onToggleRubikPlay,
                        onRunInversePrime = onRunInversePrime,
                        onSelectNode = onSelectSparseNode,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                TripaneLayoutMode.DUAL_TERMINALS -> {
                    if (isWide) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TerminalPaneCard(
                                pane = TerminalPaneId.CODEX,
                                logs = logs[TerminalPaneId.CODEX].orEmpty(),
                                accentColor = TerminalColors.SkyNeon,
                                quickChips = listOf("solve 0x742c", "github torvalds/linux", "ls", "@syncsolve"),
                                onExecuteCommand = { onExecuteCommand(TerminalPaneId.CODEX, it) },
                                onHeaderInspect = onToggleDwellVisible,
                                modifier = Modifier.weight(1f)
                            )
                            TerminalPaneCard(
                                pane = TerminalPaneId.GEMINI,
                                logs = logs[TerminalPaneId.GEMINI].orEmpty(),
                                accentColor = TerminalColors.PurpleLight,
                                quickChips = listOf("ask Summarize 6-axis sparsebundle", "ask Verify WCAG AAA status"),
                                onExecuteCommand = { onExecuteCommand(TerminalPaneId.GEMINI, it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TerminalPaneCard(
                                pane = TerminalPaneId.CODEX,
                                logs = logs[TerminalPaneId.CODEX].orEmpty(),
                                accentColor = TerminalColors.SkyNeon,
                                quickChips = listOf("solve 0x742c", "github torvalds/linux", "ls", "@syncsolve"),
                                onExecuteCommand = { onExecuteCommand(TerminalPaneId.CODEX, it) },
                                onHeaderInspect = onToggleDwellVisible
                            )
                            TerminalPaneCard(
                                pane = TerminalPaneId.GEMINI,
                                logs = logs[TerminalPaneId.GEMINI].orEmpty(),
                                accentColor = TerminalColors.PurpleLight,
                                quickChips = listOf("ask Summarize 6-axis sparsebundle"),
                                onExecuteCommand = { onExecuteCommand(TerminalPaneId.GEMINI, it) }
                            )
                        }
                    }
                }

                TripaneLayoutMode.SPLIT -> {
                    if (isWide) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TerminalPaneCard(
                                pane = TerminalPaneId.CODEX,
                                logs = logs[TerminalPaneId.CODEX].orEmpty(),
                                accentColor = TerminalColors.SkyNeon,
                                quickChips = listOf("solve 0x742c", "github torvalds/linux", "ls", "@syncsolve"),
                                onExecuteCommand = { onExecuteCommand(TerminalPaneId.CODEX, it) },
                                onHeaderInspect = onToggleDwellVisible,
                                modifier = Modifier.weight(1f)
                            )
                            RubiksSolventCanvas(
                                nodes = sparseNodes,
                                isPlaying = state.rubikPlaying,
                                zeroMotion = state.zeroMotion,
                                scaleCoeff = state.rubikScaleCoeff,
                                rotationX = state.rotationX,
                                rotationY = state.rotationY,
                                onDragRotate = onDragRotateRubik,
                                onScaleChange = onRubikScaleChange,
                                onTogglePlay = onToggleRubikPlay,
                                onRunInversePrime = onRunInversePrime,
                                onSelectNode = onSelectSparseNode,
                                modifier = Modifier.weight(1f)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                TerminalPaneCard(
                                    pane = TerminalPaneId.GEMINI,
                                    logs = logs[TerminalPaneId.GEMINI].orEmpty(),
                                    accentColor = TerminalColors.PurpleLight,
                                    quickChips = listOf("ask Explain 388608B band"),
                                    onExecuteCommand = { onExecuteCommand(TerminalPaneId.GEMINI, it) }
                                )
                                TerminalPaneCard(
                                    pane = TerminalPaneId.AMAZONQ,
                                    logs = logs[TerminalPaneId.AMAZONQ].orEmpty(),
                                    accentColor = TerminalColors.AmberNeon,
                                    quickChips = listOf("status", "help", "/settings"),
                                    onExecuteCommand = { onExecuteCommand(TerminalPaneId.AMAZONQ, it) }
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RubiksSolventCanvas(
                                nodes = sparseNodes,
                                isPlaying = state.rubikPlaying,
                                zeroMotion = state.zeroMotion,
                                scaleCoeff = state.rubikScaleCoeff,
                                rotationX = state.rotationX,
                                rotationY = state.rotationY,
                                onDragRotate = onDragRotateRubik,
                                onScaleChange = onRubikScaleChange,
                                onTogglePlay = onToggleRubikPlay,
                                onRunInversePrime = onRunInversePrime,
                                onSelectNode = onSelectSparseNode,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(TerminalPaneId.CODEX, TerminalPaneId.GEMINI, TerminalPaneId.AMAZONQ).forEach { pane ->
                                    FilterChip(
                                        selected = state.selectedCompactPane == pane,
                                        onClick = { onSelectCompactPane(pane) },
                                        label = { Text(pane.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    )
                                }
                            }

                            val activePane = state.selectedCompactPane
                            val (accent, chips) = when (activePane) {
                                TerminalPaneId.GEMINI -> TerminalColors.PurpleLight to listOf("ask Explain 388608B band", "ask Audit WCAG landmarks")
                                TerminalPaneId.AMAZONQ -> TerminalColors.AmberNeon to listOf("status", "help", "/settings")
                                else -> TerminalColors.SkyNeon to listOf("solve 0x742c", "github torvalds/linux", "ls", "@syncsolve")
                            }
                            TerminalPaneCard(
                                pane = activePane,
                                logs = logs[activePane].orEmpty(),
                                accentColor = accent,
                                quickChips = chips,
                                onExecuteCommand = { onExecuteCommand(activePane, it) },
                                onHeaderInspect = if (activePane == TerminalPaneId.CODEX) onToggleDwellVisible else null
                            )
                        }
                    }
                }
            }
        }
    }
}
