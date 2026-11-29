package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.MacroAndVfsStore
import com.example.model.VfsNode
import com.example.model.VfsNodeType
import com.example.model.WorkspaceView
import com.example.theme.TerminalColors

@Composable
fun CoreNavigationSidebar(
    activeWorkspace: WorkspaceView,
    cwd: String,
    vfsNodes: List<VfsNode>,
    canBack: Boolean,
    canForward: Boolean,
    onSelectWorkspace: (WorkspaceView) -> Unit,
    onOpenBus: () -> Unit,
    onOpenInverse: () -> Unit,
    onOpenFederation: () -> Unit,
    onOpenScreenReader: () -> Unit,
    onOpenMacroVfs: () -> Unit,
    onOpenVision: () -> Unit,
    onNavigateVfs: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onSelectVfsFile: (VfsNode) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = TerminalColors.ObsidianVoid,
        drawerContentColor = TerminalColors.TextPrimary,
        modifier = Modifier.widthIn(max = 330.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
                .systemBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("CORE NAVIGATION MATRIX", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
            Text("Workspaces & POSIX VFS Explorer", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
            HorizontalDivider(color = TerminalColors.SlateBorder)

            WorkspaceView.entries.forEach { ws ->
                NavigationDrawerItem(
                    label = { Text(ws.label, style = MaterialTheme.typography.bodyMedium) },
                    selected = activeWorkspace == ws,
                    onClick = {
                        onSelectWorkspace(ws)
                        onCloseDrawer()
                    },
                    icon = {
                        Icon(
                            imageVector = when (ws) {
                                WorkspaceView.TRIPANE -> Icons.Default.ViewColumn
                                WorkspaceView.MOTION_TRACE -> Icons.Default.Gesture
                                WorkspaceView.MERKLE -> Icons.Default.AccountTree
                                WorkspaceView.ARBITRAGE -> Icons.Default.ShowChart
                                WorkspaceView.MINING -> Icons.Default.Memory
                                WorkspaceView.MODULES -> Icons.Default.Widgets
                            },
                            contentDescription = null
                        )
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = TerminalColors.SkyDeep,
                        selectedTextColor = TerminalColors.WhitePure,
                        selectedIconColor = TerminalColors.SkyNeon,
                        unselectedTextColor = TerminalColors.TextSecondary,
                        unselectedIconColor = TerminalColors.TextMuted
                    ),
                    modifier = Modifier.testTag("drawer_ws_${ws.route}")
                )
            }

            HorizontalDivider(color = TerminalColors.SlateBorder)
            Text("TOOLS & OVERLAYS", style = MaterialTheme.typography.labelMedium, color = TerminalColors.TextMuted)

            val tools = listOf(
                Triple("Joiner Command Bus", Icons.Default.Hub, onOpenBus),
                Triple("Operand Inverse Engine", Icons.Default.Functions, onOpenInverse),
                Triple("CRYPTIC v0.9.3 Federation", Icons.Default.Lan, onOpenFederation),
                Triple("Screen Reader & Kernel", Icons.Default.AccessibilityNew, onOpenScreenReader),
                Triple("Macros & VFS Manager", Icons.Default.Terminal, onOpenMacroVfs),
                Triple("Vision Capture Engine", Icons.Default.CameraAlt, onOpenVision)
            )
            tools.forEach { (title, icon, action) ->
                TextButton(
                    onClick = {
                        action()
                        onCloseDrawer()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = TerminalColors.SkyNeon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary, modifier = Modifier.weight(1f))
                }
            }

            HorizontalDivider(color = TerminalColors.SlateBorder)

            // VFS Breadcrumb Navigator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("VIRTUAL FILE SYSTEM", style = MaterialTheme.typography.labelMedium, color = TerminalColors.EmeraldNeon)
                Row {
                    IconButton(onClick = onGoBack, enabled = canBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "VFS Back", tint = TerminalColors.TextPrimary)
                    }
                    IconButton(onClick = onGoForward, enabled = canForward, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "VFS Forward", tint = TerminalColors.TextPrimary)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                    .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(cwd, style = MaterialTheme.typography.labelMedium, color = TerminalColors.SkyNeon)
            }

            if (cwd != "/") {
                TextButton(
                    onClick = { onNavigateVfs(MacroAndVfsStore.getParentPath(cwd)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("..", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
            }

            val children = MacroAndVfsStore.getChildrenOfPath(vfsNodes, cwd)
            children.forEach { node ->
                TextButton(
                    onClick = {
                        if (node.type == VfsNodeType.DIR) onNavigateVfs(node.path)
                        else onSelectVfsFile(node)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = if (node.type == VfsNodeType.DIR) Icons.Default.Folder else Icons.Default.Description,
                        contentDescription = null,
                        tint = if (node.type == VfsNodeType.DIR) TerminalColors.AmberNeon else TerminalColors.EmeraldNeon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (node.type == VfsNodeType.DIR) "${node.name}/" else node.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = TerminalColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
