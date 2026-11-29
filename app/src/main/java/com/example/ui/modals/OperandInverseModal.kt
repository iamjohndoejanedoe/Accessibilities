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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.InverseFunctionResult
import com.example.theme.TerminalColors
import com.example.ui.canvas.InversePlotCanvas

@Composable
fun OperandInverseModal(
    result: InverseFunctionResult,
    onCompute: (String, Double) -> Unit,
    onSpeakSummary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var eqInput by remember(result.inputEquation) { mutableStateOf(result.inputEquation) }
    var yInput by remember(result.evaluationY) { mutableStateOf(result.evaluationY.toString()) }
    var showHtmlSource by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.RoseNeon, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("OPERAND INVERSE FUNCTION ENGINE", style = MaterialTheme.typography.titleMedium, color = TerminalColors.RoseNeon)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = eqInput,
                    onValueChange = { eqInput = it },
                    label = { Text("f(x)", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = yInput,
                    onValueChange = { yInput = it },
                    label = { Text("Eval y", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onCompute(eqInput, yInput.toDoubleOrNull() ?: 1.0) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("compute_inverse_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.RoseDeep)
                ) {
                    Text("Compute Inverse", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onSpeakSummary(result.ariaSummary) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Speak", style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("2x + 3" to 9.0, "x^2" to 16.0, "sin(x)" to 0.5, "1/x" to 4.0).forEach { (eq, y) ->
                    AssistChip(
                        onClick = {
                            eqInput = eq
                            yInput = y.toString()
                            onCompute(eq, y)
                        },
                        label = { Text(eq, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 36.dp)
                    )
                }
            }

            InversePlotCanvas(result = result, modifier = Modifier.fillMaxWidth().height(190.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Inverse: ${result.inverseFormula}", style = MaterialTheme.typography.titleSmall, color = TerminalColors.EmeraldNeon)
                Text("At y=${result.evaluationY}: ${result.evaluatedValue}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                Text("Domain: ${result.domainNotes}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
                Text("Geometry: ${result.geometricDescription}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.SkyNeon)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showHtmlSource = !showHtmlSource },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (showHtmlSource) "Hide HTML Equivalent" else "Show HTML Equivalent", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(result.htmlEquivalent)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Copy HTML", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (showHtmlSource) {
                Text(
                    text = result.htmlEquivalent,
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalColors.SkyNeon,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalColors.ObsidianDeep, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                )
            }
        }
    }
}
