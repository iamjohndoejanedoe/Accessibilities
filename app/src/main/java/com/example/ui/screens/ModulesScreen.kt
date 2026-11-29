package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.engine.ModuleRegistry
import com.example.theme.TerminalColors

@Composable
fun ModulesScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("COMPUTATIONAL MODULE REGISTRY", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
        ModuleRegistry.MODULES.forEach { mod ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                    .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${mod.name} (v${mod.version})", style = MaterialTheme.typography.titleSmall, color = TerminalColors.TextPrimary)
                    Text(mod.health, style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                }
                Text("${mod.id} · ${mod.category}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.SkyNeon)
                Text(mod.description, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                Text("Capabilities: ${mod.capabilities.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.PurpleLight)
                Text("Contracts: ${mod.inputContract} -> ${mod.outputContract} | CPU ${mod.cpuWeightPct}% · ${mod.memoryMb} MB", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
            }
        }
    }
}
