package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.HashInversionSolver
import com.example.model.GitHubRepoSnapshot
import com.example.model.HashDirection
import com.example.model.InversionResult
import com.example.model.SparsebundleBandNode
import com.example.theme.TerminalColors

@Composable
fun SparsebundleModal(
    node: SparsebundleBandNode,
    githubRepo: GitHubRepoSnapshot?,
    githubLoading: Boolean,
    lastInversion: InversionResult?,
    onFetchGitHub: (String) -> Unit,
    onRunSolve: (String, HashDirection) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var repoInput by remember { mutableStateOf(githubRepo?.fullName ?: "torvalds/linux") }
    var hexInput by remember(node.triggerSeedHex) { mutableStateOf(node.triggerSeedHex) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.SkyNeon, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("SPARSEBUNDLE 8MB BAND // ${node.bandId}", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
                    Text("Grid (${node.gx}, ${node.gy}, ${node.gz}) · ${node.status} · ${node.assignedDataset}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("8MB Partition", "GitHub Repo", "388,608B Trigger", "Inverse Solver").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    Text("Total Band Allocation: 8,388,608 Bytes (8.00 MiB)", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                    Text("Reserved Trigger Header: 388,608 Bytes (4.63%)", style = MaterialTheme.typography.bodySmall, color = TerminalColors.AmberNeon)
                    Text("Vector Payload Segment: 8,000,000 Bytes (95.37%)", style = MaterialTheme.typography.bodySmall, color = TerminalColors.EmeraldNeon)
                    LinearProgressIndicator(progress = { 0.9537f }, modifier = Modifier.fillMaxWidth().height(10.dp), color = TerminalColors.EmeraldNeon)
                }
                1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            label = { Text("owner/repo", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onFetchGitHub(repoInput) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (githubLoading) "..." else "Fetch", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    githubRepo?.let { snap ->
                        Text("${snap.fullName} (${snap.stars}★ · ${snap.language})", style = MaterialTheme.typography.titleSmall, color = TerminalColors.SkyNeon)
                        snap.entries.forEach { entry ->
                            Text("${entry.type.uppercase()}: ${entry.path} (${HashInversionSolver.formatCompactBytes(entry.sizeBytes)})", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                        }
                    }
                }
                2 -> {
                    val lines = remember(node.bandId, node.assignedDataset) {
                        HashInversionSolver.generate388kTriggerLines(node.bandId, node.assignedDataset)
                    }
                    lines.forEach { line ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text("Line ${line.lineIndex} · ${line.triggerHash}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.AmberNeon)
                            Text(line.content, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                        }
                    }
                }
                3 -> {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it },
                        label = { Text("Seed Hex", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { onRunSolve(hexInput, HashDirection.BACKWARD_3) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Run BigInteger Inverse Prime", style = MaterialTheme.typography.labelSmall)
                    }
                    lastInversion?.let { res ->
                        Text("Solved Prime: ${res.solvedPrime}", style = MaterialTheme.typography.titleSmall, color = TerminalColors.EmeraldNeon)
                        Text("1-Tick Bit Flip (-1 & XOR 1): ${res.oneTickFlippedHex}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.SkyNeon)
                        Text("Quotient n/(n-3): ${res.ratioQuotient} | Hues: ${res.startHue.toInt()}° -> ${res.peakHue.toInt()}° -> ${res.endHue.toInt()}°", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                    }
                }
            }
        }
    }
}
