package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.MiningOrchestrator
import com.example.model.MiningStateSnapshot
import com.example.theme.TerminalColors

@Composable
fun MiningScreen(
    miningState: MiningStateSnapshot,
    onSelectProfile: (String) -> Unit,
    onToggleLoop: () -> Unit,
    onStopLoop: () -> Unit,
    onMineCandidateBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("CRYPTIC MINING ORCHESTRATOR", style = MaterialTheme.typography.titleMedium, color = TerminalColors.AmberNeon)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiningOrchestrator.PROFILES.forEach { profile ->
                    FilterChip(
                        selected = miningState.activeProfileId == profile.id,
                        onClick = { onSelectProfile(profile.id) },
                        label = { Text(profile.id, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile("STATUS", miningState.status, TerminalColors.EmeraldNeon, Modifier.weight(1f))
                MetricTile("HASHRATE", "${miningState.hashrateMhs} MH/s", TerminalColors.SkyNeon, Modifier.weight(1f))
                MetricTile("UTILIZATION", "${miningState.workerUtilizationPct}%", TerminalColors.PurpleLight, Modifier.weight(1f))
                MetricTile("BLOCKS", "${miningState.blocksMined}", TerminalColors.AmberNeon, Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleLoop,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mining_toggle_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.EmeraldDeep)
                ) {
                    Text(if (miningState.status == "MINING") "Pause Loop" else "Start Loop", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onStopLoop,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Stop", style = MaterialTheme.typography.labelSmall, color = TerminalColors.RoseNeon)
                }
                FilledTonalButton(
                    onClick = onMineCandidateBlock,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mine_block_btn")
                ) {
                    Text("Mine Block", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("VERIFIABLE MINING RECEIPTS", style = MaterialTheme.typography.titleSmall, color = TerminalColors.SkyNeon)
            if (miningState.receipts.isEmpty()) {
                Text("No candidate blocks mined yet. Tap Mine Block to generate a SHA-256 receipt.", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
            } else {
                miningState.receipts.forEach { rcpt ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
                            .border(1.dp, TerminalColors.SlateSubtle, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text("[${rcpt.timestamp}] ${rcpt.profileId} · Nonce ${rcpt.nonceHex}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                        Text("Hash: ${rcpt.blockHashHex}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                        Text("Integrity: ${rcpt.integrityHash} · Est +${rcpt.rewardEstimate} BTC", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
            .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = color)
    }
}
