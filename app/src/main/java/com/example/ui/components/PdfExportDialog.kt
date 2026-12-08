package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TranslationLog
import com.example.util.BarkHistoryPdfExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Modal dialog that previews and exports recorded bark translation history logs into
 * a shareable PDF document (via FileProvider ShareSheet or SAF CreateDocument).
 */
@Composable
fun PdfExportDialog(
    logs: List<TranslationLog>,
    onDismissRequest: () -> Unit,
    onPdfGenerated: ((java.io.File) -> Unit)? = null
) {
    val context = LocalContext.current
    var reportTitle by remember {
        mutableStateOf("BarkTalk Canine Translation History Report")
    }
    var lastExportedFileName by remember { mutableStateOf<String?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outStream ->
                    BarkHistoryPdfExporter.writePdfToStream(logs, outStream, reportTitle)
                }
                Toast.makeText(
                    context,
                    "PDF saved successfully! (${logs.size} translations)",
                    Toast.LENGTH_SHORT
                ).show()
                onDismissRequest()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Failed saving PDF: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val avgDb = remember(logs) {
        if (logs.isNotEmpty()) logs.map { it.intensityDb }.average().toInt() else 0
    }
    val avgPitch = remember(logs) {
        if (logs.isNotEmpty()) logs.map { it.dominantPitchHz }.average().toInt() else 0
    }

    BarkModalDialog(
        onDismissRequest = onDismissRequest,
        title = "Export History to PDF",
        subtitle = "Shareable A4 report with timestamps & AI translations",
        icon = Icons.Default.PictureAsPdf,
        testTagName = "pdf_export_dialog",
        footerContent = {
            TextButton(
                onClick = onDismissRequest,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("close_pdf_dialog_button")
            ) {
                Text("Close")
            }
        }
    ) {
        OutlinedTextField(
            value = reportTitle,
            onValueChange = { reportTitle = it },
            label = { Text("PDF Report Title") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pdf_report_title_input")
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "PDF Contents Summary",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PdfStatPill(label = "Entries", value = "${logs.size}", modifier = Modifier.weight(1f))
                    PdfStatPill(label = "Avg Volume", value = "$avgDb dB", modifier = Modifier.weight(1f))
                    PdfStatPill(label = "Avg Pitch", value = "$avgPitch Hz", modifier = Modifier.weight(1f))
                }

                Text(
                    text = "Includes timestamps, active dog profile, AI translations, inner thoughts & urgency badges.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        lastExportedFileName?.let { fileName ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_generated_status_banner")
            ) {
                Text(
                    text = "✓ Generated $fileName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val pdfFile = BarkHistoryPdfExporter.exportAndShareLogs(
                        context = context,
                        logs = logs,
                        reportTitle = reportTitle.ifBlank { "BarkTalk Canine Translation History Report" }
                    )
                    lastExportedFileName = pdfFile.name
                    onPdfGenerated?.invoke(pdfFile)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_share_pdf_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Generate & Share PDF")
            }

            OutlinedButton(
                onClick = {
                    val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    savePdfLauncher.launch("BarkTalk_History_$dateStamp.pdf")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_pdf_to_device_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Save PDF to Device")
            }
        }
    }
}

@Composable
private fun PdfStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
