package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.WorkstationState
import com.example.model.WorkspaceView
import com.example.theme.TerminalColors

@Composable
fun MerkleHeaderNav(
    state: WorkstationState,
    onOpenMenu: () -> Unit,
    onSelectWorkspace: (WorkspaceView) -> Unit,
    onToggleTts: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenBus: () -> Unit,
    onOpenInverse: () -> Unit,
    onOpenFederation: () -> Unit,
    onOpenScreenReader: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TerminalColors.ObsidianDeep)
            .border(1.dp, TerminalColors.SlateBorder)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_sidebar_btn")
                ) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = stringResource(R.string.cd_open_menu),
                        tint = TerminalColors.SkyNeon
                    )
                }
                Column {
                    Text(
                        text = "TERMINAL MESH",
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalColors.TextPrimary
                    )
                    Text(
                        text = "AE.SL6 · ${state.overlapRate}% · ${state.activeNodesInLane}n",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalColors.EmeraldNeon
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleTts,
                    modifier = Modifier.size(48.dp).testTag("header_tts_btn")
                ) {
                    Icon(
                        imageVector = if (state.speechSynthesisEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = stringResource(R.string.cd_toggle_tts),
                        tint = if (state.speechSynthesisEnabled) TerminalColors.EmeraldNeon else TerminalColors.TextMuted
                    )
                }
                IconButton(
                    onClick = onTogglePrivacy,
                    modifier = Modifier.size(48.dp).testTag("header_privacy_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = stringResource(R.string.cd_toggle_privacy),
                        tint = if (state.privacyShield) TerminalColors.RoseNeon else TerminalColors.TextMuted
                    )
                }
                IconButton(
                    onClick = onOpenBus,
                    modifier = Modifier.size(48.dp).testTag("header_bus_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = stringResource(R.string.cd_open_bus),
                        tint = TerminalColors.SkyNeon
                    )
                }
                IconButton(
                    onClick = onOpenInverse,
                    modifier = Modifier.size(48.dp).testTag("header_inverse_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Functions,
                        contentDescription = stringResource(R.string.cd_open_inverse),
                        tint = TerminalColors.RoseNeon
                    )
                }
                IconButton(
                    onClick = onOpenFederation,
                    modifier = Modifier.size(48.dp).testTag("header_federation_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lan,
                        contentDescription = stringResource(R.string.cd_open_federation),
                        tint = TerminalColors.PurpleLight
                    )
                }
                IconButton(
                    onClick = onOpenScreenReader,
                    modifier = Modifier.size(48.dp).testTag("header_screenreader_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessibilityNew,
                        contentDescription = stringResource(R.string.cd_open_screen_reader),
                        tint = TerminalColors.AmberNeon
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(48.dp).testTag("header_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = TerminalColors.TextSecondary
                    )
                }
            }
        }

        // Workspace Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorkspaceView.entries.forEach { view ->
                val selected = state.activeWorkspace == view
                FilterChip(
                    selected = selected,
                    onClick = { onSelectWorkspace(view) },
                    label = {
                        Text(
                            text = view.shortLabel,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("workspace_tab_${view.route}"),
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TerminalColors.SkyDeep,
                        selectedLabelColor = TerminalColors.WhitePure,
                        containerColor = TerminalColors.SlatePanel,
                        labelColor = TerminalColors.TextSecondary
                    )
                )
            }
        }
    }
}
