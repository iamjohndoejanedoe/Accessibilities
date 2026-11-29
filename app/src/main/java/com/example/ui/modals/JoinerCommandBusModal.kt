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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.BusStepResult
import com.example.engine.JoinerCommandBus
import com.example.theme.TerminalColors

@Composable
fun JoinerCommandBusModal(
    trace: List<BusStepResult>,
    history: List<String>,
    onExecutePipeline: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pipelineInput by remember { mutableStateOf(JoinerCommandBus.PRESETS.first().pipeline) }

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
                Text("UNIVERSAL JOINER COMMAND BUS", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            OutlinedTextField(
                value = pipelineInput,
                onValueChange = { pipelineInput = it },
                label = { Text("Pipeline (target: cmd -> target: cmd)", style = MaterialTheme.typography.labelSmall) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onExecutePipeline(pipelineInput) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("execute_bus_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.SkyDeep)
            ) {
                Text("Execute Chained Pipeline", style = MaterialTheme.typography.labelMedium)
            }

            Text("PRESET PIPELINES", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
            JoinerCommandBus.PRESETS.forEach { preset ->
                OutlinedButton(
                    onClick = {
                        pipelineInput = preset.pipeline
                        onExecutePipeline(preset.pipeline)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(preset.title, style = MaterialTheme.typography.labelSmall, color = TerminalColors.SkyNeon)
                        Text(preset.description, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
                    }
                }
            }

            if (trace.isNotEmpty()) {
                Text("EXECUTION TRACE", style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                trace.forEach { step ->
                    Text(
                        text = "[#${step.index + 1}] ${step.target}: ${step.command} -> ${step.output} (${step.latencyMs}ms)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TerminalColors.TextPrimary
                    )
                }
            }

            if (history.isNotEmpty()) {
                Text("RECENT DISPATCHES", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
                history.take(4).forEach { item ->
                    Text(item, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                }
            }
        }
    }
}
