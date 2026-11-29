package com.example.ui.modals

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.theme.TerminalColors

@Composable
fun VisionCaptureModal(
    bitmap: Bitmap?,
    analysisText: String?,
    isLoading: Boolean,
    onPickPhoto: () -> Unit,
    onAnalyze: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var prompt by remember { mutableStateOf("Extract code, hashes, terminal telemetry, and accessibility findings.") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .background(TerminalColors.ObsidianVoid, RoundedCornerShape(14.dp))
                .border(1.5.dp, TerminalColors.PurpleLight, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("VISION CAPTURE ENGINE (GEMINI)", style = MaterialTheme.typography.titleMedium, color = TerminalColors.PurpleLight)
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
            }

            Button(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Select Image via Android Photo Picker", style = MaterialTheme.typography.labelSmall)
            }

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Selected vision capture image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(TerminalColors.ObsidianDeep, RoundedCornerShape(8.dp))
                )
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Vision Prompt", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onAnalyze(prompt) },
                enabled = bitmap != null && !isLoading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (isLoading) "Analyzing via Firebase AI Logic..." else "Analyze Image with Gemini", style = MaterialTheme.typography.labelSmall)
            }

            if (!analysisText.isNullOrBlank()) {
                Text(
                    text = analysisText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalColors.EmeraldNeon,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TerminalColors.SlatePanel, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                )
            }

            Text(
                text = "Termux Helper: \$BIN_DIR/vision_scan --source photo_picker --model gemini-3.8-flash",
                style = MaterialTheme.typography.labelSmall,
                color = TerminalColors.TextMuted
            )
        }
    }
}
