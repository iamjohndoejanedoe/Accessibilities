package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.WorkstationState
import com.example.theme.TerminalColors

@Composable
fun SettingsModal(
    state: WorkstationState,
    onAutoOptimize: () -> Unit,
    onToggleZeroMotion: () -> Unit,
    onToggleSpeech: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleGradient: () -> Unit,
    onToggleMarginDocked: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLaunchScreensaver: () -> Unit,
    onReset4DCamera: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.SkyNeon, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("WORKSTATION ACCESSIBILITY MATRIX", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Button(
                onClick = onAutoOptimize,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_auto_opt_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.EmeraldDeep)
            ) {
                Text("Auto-Optimize WCAG AAA Accessibility", style = MaterialTheme.typography.labelMedium)
            }

            SettingSwitchRow("Zero-Motion Mode", state.zeroMotion, onToggleZeroMotion)
            SettingSwitchRow("Screen Reader TTS Synthesis", state.speechSynthesisEnabled, onToggleSpeech)
            SettingSwitchRow("Lighting Gradient Theme", state.gradientTheme, onToggleGradient)
            SettingSwitchRow("Margin Docking", state.marginDocked, onToggleMarginDocked)
            SettingSwitchRow("Privacy Shield Mask", state.privacyShield, onTogglePrivacy)

            Text("Speech Rate: ${String.format("%.2f", state.speechRate)}x", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
            Slider(value = state.speechRate, onValueChange = onSpeechRateChange, valueRange = 0.7f..2.0f)

            Text("Text Brightness: ${(state.textBrightness * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
            Slider(value = state.textBrightness, onValueChange = onBrightnessChange, valueRange = 0.4f..1.0f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onLaunchScreensaver()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("6-Axis Screensaver", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onReset4DCamera,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Reset 4D Camera", style = MaterialTheme.typography.labelSmall)
                }
            }

            TextButton(
                onClick = {
                    onDismiss()
                    onOpenShortcuts()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("View Shortcuts & CLI Matrix", style = MaterialTheme.typography.labelMedium, color = TerminalColors.SkyNeon)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
