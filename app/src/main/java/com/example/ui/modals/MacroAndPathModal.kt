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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.MacroAndVfsStore
import com.example.model.TerminalMacro
import com.example.model.VfsNode
import com.example.model.VfsNodeType
import com.example.theme.TerminalColors

@Composable
fun MacroAndPathModal(
    macros: List<TerminalMacro>,
    cwd: String,
    vfsNodes: List<VfsNode>,
    onRunMacro: (TerminalMacro) -> Unit,
    onSaveMacro: (String, String, String) -> Unit,
    onDeleteMacro: (String) -> Unit,
    onNavigateVfs: (String) -> Unit,
    onMountDeviceFile: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var mName by remember { mutableStateOf("@custom") }
    var mCmd by remember { mutableStateOf("solve 0x742c") }
    var mDesc by remember { mutableStateOf("User macro") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.EmeraldNeon, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("MACROS & POSIX VFS EXPLORER", style = MaterialTheme.typography.titleMedium, color = TerminalColors.EmeraldNeon)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Macros (${macros.size})") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("POSIX VFS") }, modifier = Modifier.heightIn(min = 48.dp))
            }

            if (tab == 0) {
                macros.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${m.name} -> ${m.command}", style = MaterialTheme.typography.titleSmall, color = TerminalColors.SkyNeon)
                            Text(m.description, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
                        }
                        Row {
                            TextButton(onClick = { onRunMacro(m); onDismiss() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Run") }
                            TextButton(onClick = { onDeleteMacro(m.id) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Del", color = TerminalColors.RoseNeon) }
                        }
                    }
                }
                OutlinedTextField(value = mName, onValueChange = { mName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mCmd, onValueChange = { mCmd = it }, label = { Text("Command") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mDesc, onValueChange = { mDesc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onSaveMacro(mName, mCmd, mDesc) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Save Macro")
                }
            } else {
                Text("CWD: $cwd", style = MaterialTheme.typography.titleSmall, color = TerminalColors.SkyNeon)
                Button(onClick = onMountDeviceFile, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Mount File into VFS (SAF Picker)")
                }
                MacroAndVfsStore.getChildrenOfPath(vfsNodes, cwd).forEach { node ->
                    TextButton(
                        onClick = { if (node.type == VfsNodeType.DIR) onNavigateVfs(node.path) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (node.type == VfsNodeType.DIR) "[DIR] ${node.name}/" else "[FILE] ${node.name} (${node.sizeBytes}B)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TerminalColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
