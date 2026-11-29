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
import com.example.engine.CrypticFederationEngine
import com.example.model.*
import com.example.theme.TerminalColors

@Composable
fun FederationDrawerModal(
    upstreamProbeResult: String,
    bridgeChallenge: BridgeChallengeState,
    mcpSessions: List<McpSessionEntry>,
    mcpLastOutput: String,
    browserApprovals: List<BrowserApprovalItem>,
    auditEvents: List<CrypticAuditEvent>,
    onProbeUpstream: () -> Unit,
    onIssueChallenge: () -> Unit,
    onVerifyChallenge: () -> Unit,
    onMintMcpSession: () -> Unit,
    onRunMcpTool: (String) -> Unit,
    onDecideApproval: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Registry", "Bridge (7331)", "ChatGPT MCP", "Browser", "CrypticBus")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.PurpleLight, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CRYPTIC v0.9.3 FEDERATION", style = MaterialTheme.typography.titleMedium, color = TerminalColors.PurpleLight)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(title, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    Button(onClick = onProbeUpstream, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Probe Upstream api.crypticnews.org", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(upstreamProbeResult, style = MaterialTheme.typography.bodySmall, color = TerminalColors.EmeraldNeon)
                    CrypticFederationEngine.REMOVED_ASSUMPTIONS.forEach { note ->
                        Text(note, style = MaterialTheme.typography.bodySmall, color = TerminalColors.RoseNeon)
                    }
                    CrypticFederationEngine.SERVICES.forEach { svc ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text("${svc.name} (${svc.port ?: "HTTPS"})", style = MaterialTheme.typography.labelMedium, color = TerminalColors.SkyNeon)
                            Text("${svc.protocol} · ${svc.origin}${svc.healthPath}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                            Text(svc.notes, style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
                        }
                    }
                }
                1 -> {
                    Text("Device ID: ${bridgeChallenge.deviceId}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onIssueChallenge, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Issue HMAC Challenge", style = MaterialTheme.typography.labelSmall)
                        }
                        FilledTonalButton(onClick = onVerifyChallenge, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Verify Receipt", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("Challenge: ${bridgeChallenge.challengeId.ifEmpty { "None" }}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.SkyNeon)
                    Text("Nonce: ${bridgeChallenge.nonceHex.ifEmpty { "None" }}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
                    Text("Verified: ${bridgeChallenge.verified} · Receipt: ${bridgeChallenge.receiptToken}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.EmeraldNeon)
                }
                2 -> {
                    Button(onClick = onMintMcpSession, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Mint Scoped MCP Operator Session", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cryptic_status", "cryptic_registry", "telemetry_snapshot").forEach { tool ->
                            AssistChip(onClick = { onRunMcpTool(tool) }, label = { Text(tool, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text(mcpLastOutput, style = MaterialTheme.typography.bodySmall, color = TerminalColors.EmeraldNeon)
                    mcpSessions.forEach { s ->
                        Text("${s.sessionId} (${s.protocolVersion}) · ${s.scopes.joinToString(",")}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextSecondary)
                    }
                }
                3 -> {
                    CrypticFederationEngine.BROWSER_RULES.forEach { rule ->
                        Text("${rule.actionName} [${rule.riskTier}] - ${rule.description}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                    }
                    HorizontalDivider(color = TerminalColors.SlateBorder)
                    browserApprovals.forEach { appr ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${appr.actionName} (${appr.status})", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextPrimary)
                                Text(appr.targetOrigin, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
                            }
                            if (appr.status == "PENDING") {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onDecideApproval(appr.id, true) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Allow") }
                                    TextButton(onClick = { onDecideApproval(appr.id, false) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Deny") }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    auditEvents.forEach { ev ->
                        Text("[${ev.timestamp}] [${ev.subsystem}] ${ev.status}: ${ev.message}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                    }
                }
            }
        }
    }
}
