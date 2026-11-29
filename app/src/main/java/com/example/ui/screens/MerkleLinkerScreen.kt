package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.theme.TerminalColors
import com.example.ui.canvas.MerkleForestCanvas
import com.example.ui.components.BaseValueTrackers
import com.example.ui.components.DatasetVaultPanel
import com.example.ui.components.TerminalPaneCard

@Composable
fun MerkleLinkerScreen(
    state: WorkstationState,
    logs: Map<TerminalPaneId, List<TerminalLog>>,
    emDashChains: List<EmDashChain>,
    baseTrackers: List<BaseValueRecord>,
    onSelectForestMode: (ForestMode) -> Unit,
    onSelectAspect: (CanvasAspectRatio) -> Unit,
    onToggleReticle: () -> Unit,
    onToggleZeroMotion: () -> Unit,
    onToggleVoid: () -> Unit,
    onDragRotate: (Float, Float) -> Unit,
    onMaximizeLinkability: () -> Unit,
    onForceInverseSplit: () -> Unit,
    onExecuteCommand: (TerminalPaneId, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ForestMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.forestMode == mode,
                        onClick = { onSelectForestMode(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CanvasAspectRatio.entries.forEach { ratio ->
                    FilterChip(
                        selected = state.forestAspectRatio == ratio,
                        onClick = { onSelectAspect(ratio) },
                        label = { Text(ratio.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                FilterChip(
                    selected = state.showReticle,
                    onClick = onToggleReticle,
                    label = { Text("Reticle", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = state.zeroMotion,
                    onClick = onToggleZeroMotion,
                    label = { Text("Zero-Motion", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = state.voidActive,
                    onClick = onToggleVoid,
                    label = { Text("void(0)", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            val canvasModifier = if (state.forestAspectRatio.ratio != null) {
                Modifier.fillMaxWidth().aspectRatio(state.forestAspectRatio.ratio)
            } else {
                Modifier.fillMaxWidth().height(270.dp)
            }

            MerkleForestCanvas(
                mode = state.forestMode,
                zeroMotion = state.zeroMotion,
                voidActive = state.voidActive,
                isHalvedSplit = state.isHalvedSplitState,
                telemetryHue = state.telemetryHue,
                scale = state.forestScale,
                showReticle = state.showReticle,
                rotationX = state.rotationX,
                rotationY = state.rotationY,
                onDragRotate = onDragRotate,
                modifier = canvasModifier
            )
        }

        BaseValueTrackers(
            trackers = baseTrackers,
            overlapRate = state.overlapRate,
            telemetryHue = state.telemetryHue
        )

        DatasetVaultPanel(
            state = state,
            emDashChains = emDashChains,
            onMaximizeLinkability = onMaximizeLinkability,
            onForceInverseSplit = onForceInverseSplit
        )

        TerminalPaneCard(
            pane = TerminalPaneId.DRIVE_T1,
            logs = logs[TerminalPaneId.DRIVE_T1].orEmpty(),
            accentColor = TerminalColors.SkyNeon,
            quickChips = listOf("query Mendoza", "link", "status"),
            onExecuteCommand = { onExecuteCommand(TerminalPaneId.DRIVE_T1, it) }
        )

        TerminalPaneCard(
            pane = TerminalPaneId.MERKLE_T2,
            logs = logs[TerminalPaneId.MERKLE_T2].orEmpty(),
            accentColor = TerminalColors.RoseNeon,
            quickChips = listOf("mine", "split", "void", "solve 0x742c"),
            onExecuteCommand = { onExecuteCommand(TerminalPaneId.MERKLE_T2, it) }
        )
    }
}
