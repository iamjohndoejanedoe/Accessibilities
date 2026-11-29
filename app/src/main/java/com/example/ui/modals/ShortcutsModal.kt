package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.AccessibilityKernel
import com.example.theme.TerminalColors

@Composable
fun ShortcutsModal(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.SkyNeon, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("WORKSTATION CLI & SHORTCUTS MATRIX", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            AccessibilityKernel.SHORTCUTS.forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.commandOrKey, style = MaterialTheme.typography.titleSmall, color = TerminalColors.EmeraldNeon)
                        Text(item.category, style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
                    }
                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                }
            }
        }
    }
}
