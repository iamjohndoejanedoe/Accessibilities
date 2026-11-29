package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.LogSeverity
import com.example.model.TerminalLog
import com.example.model.TerminalPaneId
import com.example.theme.LocalTerminalVisualConfig
import com.example.theme.TerminalColors

@Composable
fun TerminalPaneCard(
    pane: TerminalPaneId,
    logs: List<TerminalLog>,
    accentColor: Color,
    quickChips: List<String>,
    onExecuteCommand: (String) -> Unit,
    onHeaderInspect: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var inputText by remember(pane) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val visual = LocalTerminalVisualConfig.current

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${pane.label.uppercase()} :${pane.port}",
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor
                )
                Text(
                    text = "${logs.size} log lines · WCAG AAA",
                    style = MaterialTheme.typography.labelSmall,
                    color = TerminalColors.TextMuted
                )
            }
            if (onHeaderInspect != null) {
                IconButton(
                    onClick = onHeaderInspect,
                    modifier = Modifier.size(48.dp).testTag("inspect_dwell_btn")
                ) {
                    Icon(Icons.Default.Info, contentDescription = "Toggle Dwell Metadata Inspector", tint = accentColor)
                }
            }
        }

        // Quick command chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickChips.forEach { chip ->
                AssistChip(
                    onClick = { onExecuteCommand(chip) },
                    label = { Text(chip, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.heightIn(min = 36.dp),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = TerminalColors.SlatePanel,
                        labelColor = TerminalColors.TextSecondary
                    )
                )
            }
        }

        // Log viewport
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(8.dp))
                .border(1.dp, TerminalColors.SlateSubtle, RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(logs, key = { it.id }) { log ->
                val color = when (log.severity) {
                    LogSeverity.SUCCESS -> TerminalColors.EmeraldNeon
                    LogSeverity.ERROR -> TerminalColors.RoseNeon
                    LogSeverity.WARN -> TerminalColors.AmberNeon
                    LogSeverity.AI -> TerminalColors.PurpleLight
                    LogSeverity.SYSTEM -> TerminalColors.SkyNeon
                    LogSeverity.INFO -> TerminalColors.TextPrimary
                }
                Text(
                    text = "[${log.timestamp}] ${log.text}",
                    style = MaterialTheme.typography.bodySmall,
                    color = visual.modulateText(color)
                )
            }
        }

        // Command input bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("${pane.promptPrefix} command...", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = TerminalColors.TextPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (inputText.isNotBlank()) {
                        onExecuteCommand(inputText)
                        inputText = ""
                    }
                }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_input_${pane.name.lowercase()}"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = TerminalColors.SlateBorder,
                    focusedContainerColor = TerminalColors.ObsidianVoid,
                    unfocusedContainerColor = TerminalColors.ObsidianVoid
                )
            )
            FilledIconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onExecuteCommand(inputText)
                        inputText = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("terminal_send_${pane.name.lowercase()}"),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accentColor,
                    contentColor = TerminalColors.ObsidianVoid
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute terminal command")
            }
        }
    }
}
