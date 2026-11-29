package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.theme.TerminalColors

@Composable
fun CoreNavigationFooter(
    activeWorkspaceLabel: String,
    onOpenBus: () -> Unit,
    onOpenInverse: () -> Unit,
    onOpenScreenReader: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(TerminalColors.ObsidianDeep, RoundedCornerShape(8.dp))
            .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Terminal Mesh · $activeWorkspaceLabel · WCAG AAA",
            style = MaterialTheme.typography.labelSmall,
            color = TerminalColors.TextMuted
        )
        TextButton(onClick = onOpenBus, modifier = Modifier.heightIn(min = 48.dp)) { Text("Bus", style = MaterialTheme.typography.labelSmall) }
        TextButton(onClick = onOpenInverse, modifier = Modifier.heightIn(min = 48.dp)) { Text("Inverse", style = MaterialTheme.typography.labelSmall) }
        TextButton(onClick = onOpenScreenReader, modifier = Modifier.heightIn(min = 48.dp)) { Text("Reader", style = MaterialTheme.typography.labelSmall) }
        TextButton(onClick = onOpenShortcuts, modifier = Modifier.heightIn(min = 48.dp)) { Text("Shortcuts", style = MaterialTheme.typography.labelSmall) }
        TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) { Text("Settings", style = MaterialTheme.typography.labelSmall) }
    }
}
