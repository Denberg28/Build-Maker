package com.denberg28.buildmaker.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.denberg28.buildmaker.domain.MarketingExporter
import com.denberg28.buildmaker.domain.ReadinessEvaluator
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.ui.components.ReadinessCard
import com.denberg28.buildmaker.ui.components.SectionCard
import com.denberg28.buildmaker.ui.state.BuildMakerUiState
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.theme.BuildMakerSpacing
import java.io.File

// Export — Marketing readiness review, datasheet preview, and local PDF / ZIP Build Pack sharing
@Composable
fun ExportTab(
    project: BuildProject,
    state: BuildMakerUiState,
    viewModel: BuildMakerViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val authority = "${context.packageName}.fileprovider"

    val readiness = remember(project) { ReadinessEvaluator.evaluate(project) }
    val marketingCopy = remember(project) { MarketingExporter.buildSocialMarketingCopy(project) }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${project.title} (${project.revision}) — Build Maker Pack")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, chooserTitle)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = BuildMakerSpacing.ScreenHorizontalPadding,
                vertical = BuildMakerSpacing.ScreenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(BuildMakerSpacing.SectionGap)
    ) {
        ReadinessCard(report = readiness, showChecklist = true)

        SectionCard(
            title = "Generate Offline Build & Marketing Pack",
            subtitle = "Creates Datasheet PDF, Schematic SVG, Wiring & BOM CSV, Markdown README, and full media ZIP locally"
        ) {
            Button(
                onClick = { viewModel.generateExportPack() },
                enabled = !state.isExporting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Building PDF & ZIP Pack...")
                } else {
                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Build Pack")
                }
            }

            val exported = state.lastExport
            if (exported != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Generated: ${exported.zipFile.name} (${exported.zipFile.length() / 1024} KB)",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { shareFile(exported.pdfFile, "application/pdf", "Share Datasheet PDF") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = { shareFile(exported.zipFile, "application/zip", "Share Build Pack ZIP") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share ZIP")
                    }
                }
            }
        }

        SectionCard(
            title = "Ready-to-Post Marketing Copy",
            subtitle = "Generated from your product data, highlights, BOM, and media counts",
            headerAction = {
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(marketingCopy)) }
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }
            }
        ) {
            Text(
                text = marketingCopy,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
