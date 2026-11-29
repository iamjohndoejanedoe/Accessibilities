package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BaseValueRecord
import com.example.model.EmDashChain
import com.example.model.WorkstationState
import com.example.theme.TerminalColors

private val LINKED_DATASETS = listOf(
    "School Yearbooks" to "98.4%",
    "Health Records" to "94.1%",
    "Google Person Finder" to "99.0%",
    "Google Plus Vector" to "96.8%",
    "Tax Filing Records" to "97.2%",
    "501(c)(3) Organizations" to "98.9%"
)

@Composable
fun DatasetVaultPanel(
    state: WorkstationState,
    emDashChains: List<EmDashChain>,
    onMaximizeLinkability: () -> Unit,
    onForceInverseSplit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
            .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("MULTI-DATASET REPOSITORY VAULT", style = MaterialTheme.typography.titleSmall, color = TerminalColors.SkyNeon)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LINKED_DATASETS.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (name, pct) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                                .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(name, style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextPrimary)
                            Text("Linkability $pct", style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                        }
                    }
                }
            }
        }

        // Correlating Lane State Monitor
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
                .border(1.dp, if (state.isHalvedSplitState) TerminalColors.RoseNeon else TerminalColors.EmeraldNeon.copy(0.5f), RoundedCornerShape(8.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isHalvedSplitState) "32bit:64bit INVERSE SPLIT ACTIVE" else "4-LANE CORRELATING MONITOR",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isHalvedSplitState) TerminalColors.RoseNeon else TerminalColors.EmeraldNeon
                )
                Text(
                    text = "Active Lane Nodes: ${state.activeNodesInLane}/14 · Rate: ${state.computationRate} ops/s",
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalColors.TextMuted
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onMaximizeLinkability,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("maximize_linkability_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.EmeraldDeep, contentColor = TerminalColors.TextPrimary)
            ) {
                Text("Maximize Link", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onForceInverseSplit,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("force_inverse_split_btn")
            ) {
                Text("Inverse Split", style = MaterialTheme.typography.labelSmall, color = TerminalColors.RoseNeon)
            }
        }

        Text("PROCEDURAL EM-DASH [—] STREAM", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            emDashChains.take(5).forEach { ch ->
                Text(
                    text = "[${ch.timestamp}] ${ch.sourceLabel} —(${ch.surname})—> ${ch.targetLabel} (${String.format("%.2f", ch.correlationScore)}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun BaseValueTrackers(
    trackers: List<BaseValueRecord>,
    overlapRate: Double,
    telemetryHue: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        trackers.forEach { t ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(TerminalColors.ObsidianDeep, RoundedCornerShape(8.dp))
                    .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Text(t.stackName, style = MaterialTheme.typography.labelSmall, color = TerminalColors.SkyNeon)
                Text("(base)/1 ${if (t.deviation >= 0) "+" else ""}${t.deviation}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
            }
        }
        Column(
            modifier = Modifier
                .weight(1.1f)
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(8.dp))
                .border(1.dp, Color.hsv(telemetryHue.mod(360f), 0.8f, 0.9f), RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            Text("OVERLAP / LED", style = MaterialTheme.typography.labelSmall, color = TerminalColors.RoseNeon)
            Text("${String.format("%.2f", overlapRate)}% · ${telemetryHue.toInt()}°", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
        }
    }
}
