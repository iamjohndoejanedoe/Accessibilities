package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.AccessibilityKernel
import com.example.model.Announcement
import com.example.model.WorkstationState
import com.example.theme.TerminalColors

@Composable
fun ScreenReaderOverlayPanel(
    state: WorkstationState,
    announcements: List<Announcement>,
    onSpeakText: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleExpandedSpacing: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var triadN by remember { mutableFloatStateOf(4f) }
    val clipboard = LocalClipboardManager.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.AmberNeon, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SCREEN READER & ACCESSIBILITY KERNEL", style = MaterialTheme.typography.titleMedium, color = TerminalColors.AmberNeon)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Live Feed", "Recommendations", "Voice & Visuals").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            when (tab) {
                0 -> {
                    announcements.forEach { ann ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text("[${ann.timestamp}] ${ann.type.name}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.AmberNeon)
                            Text(ann.text, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { onSpeakText(ann.text) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Speak") }
                                TextButton(onClick = { clipboard.setText(AnnotatedString(ann.text)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Copy") }
                            }
                        }
                    }
                }
                1 -> {
                    AccessibilityKernel.RECOMMENDATIONS.forEach { rec ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall, color = TerminalColors.SkyNeon)
                            Text(rec.subtitle, style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                            Text(rec.body, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                            if (rec.id == "ae_triad") {
                                val nInt = triadN.toInt()
                                val eval = AccessibilityKernel.evaluateTriad(nInt)
                                Text("Interactive I($nInt) = ${String.format("%.2f", eval)}", style = MaterialTheme.typography.labelMedium, color = TerminalColors.AmberNeon)
                                Slider(value = triadN, onValueChange = { triadN = it }, valueRange = 1f..12f, steps = 10)
                            }
                        }
                    }
                }
                2 -> {
                    Text("Text Scale: ${(state.fontScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                    Slider(value = state.fontScale, onValueChange = onFontScaleChange, valueRange = 1.0f..1.5f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Expanded Dyslexic Letter Spacing", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                        Switch(checked = state.expandedSpacing, onCheckedChange = { onToggleExpandedSpacing() })
                    }
                    Button(
                        onClick = { onSpeakText("Terminal Mesh audio telemetry verification chime active.") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Test Screen Reader Chime", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
