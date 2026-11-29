package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.theme.TerminalColors

@Composable
fun DocumentDwellCard(
    isLocked: Boolean,
    runtimeToken: String,
    onToggleLock: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TerminalColors.ObsidianVoid, RoundedCornerShape(10.dp))
            .border(
                1.5.dp,
                if (isLocked) TerminalColors.RoseNeon else TerminalColors.SkyNeon,
                RoundedCornerShape(10.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[LOADED DOCUMENT METADATA]",
                style = MaterialTheme.typography.titleSmall,
                color = TerminalColors.SkyNeon
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onToggleLock, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(
                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (isLocked) "Unlock document metadata" else "Lock document metadata",
                        tint = if (isLocked) TerminalColors.RoseNeon else TerminalColors.SkyNeon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isLocked) "LOCKED" else "LOCK", style = MaterialTheme.typography.labelSmall)
                }
                if (!isLocked) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Text("File Reference: system_specification.md", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
        Text("Topology: 6-Axis Sierpinski Mesh · AE.SL6.DUALTRACE.4P", style = MaterialTheme.typography.bodySmall, color = TerminalColors.EmeraldNeon)
        Text("Runtime Token: ${runtimeToken.take(16)}...", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
    }
}
