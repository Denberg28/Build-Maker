package com.denberg28.buildmaker.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.MediaAsset
import com.denberg28.buildmaker.model.MediaType
import com.denberg28.buildmaker.ui.components.LocalMediaThumbnail
import com.denberg28.buildmaker.ui.components.SectionCard
import com.denberg28.buildmaker.ui.components.StatusPill
import com.denberg28.buildmaker.ui.state.BuildMakerViewModel
import com.denberg28.buildmaker.ui.theme.BuildMakerColors
import com.denberg28.buildmaker.ui.theme.BuildMakerSpacing
import java.io.File
import java.util.Locale

// Capture — Camera photo/video capture and local document import with role tagging
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaCaptureTab(
    project: BuildProject,
    viewModel: BuildMakerViewModel
) {
    val context = LocalContext.current
    val authority = "${context.packageName}.fileprovider"

    var selectedRole by remember { mutableStateOf(CaptureRole.HERO_SHOT) }
    var nextCaption by remember { mutableStateOf("") }
    var pendingCapture by remember { mutableStateOf<Triple<File, String, MediaType>?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var editingAsset by remember { mutableStateOf<MediaAsset?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val pending = pendingCapture
        pendingCapture = null
        if (ok && pending != null) {
            viewModel.registerCapturedMedia(
                file = pending.first,
                relativePath = pending.second,
                type = MediaType.PHOTO,
                role = selectedRole,
                caption = nextCaption
            )
            nextCaption = ""
        } else {
            pending?.first?.delete()
        }
    }

    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok ->
        val pending = pendingCapture
        pendingCapture = null
        if (ok && pending != null) {
            viewModel.registerCapturedMedia(
                file = pending.first,
                relativePath = pending.second,
                type = MediaType.VIDEO,
                role = selectedRole,
                caption = nextCaption
            )
            nextCaption = ""
        } else {
            pending?.first?.delete()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingPermissionAction
        pendingPermissionAction = null
        if (granted && action != null) {
            action()
        }
    }

    val importImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val type = if (selectedRole == CaptureRole.SCHEMATIC_REF) {
                MediaType.SCHEMATIC_IMAGE
            } else {
                MediaType.PHOTO
            }
            viewModel.importMediaUri(uri, type, selectedRole, nextCaption)
            nextCaption = ""
        }
    }

    val importVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importMediaUri(uri, MediaType.VIDEO, selectedRole, nextCaption)
            nextCaption = ""
        }
    }

    fun launchWithCameraPermission(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingPermissionAction = action
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startCameraCapture(type: MediaType) {
        launchWithCameraPermission {
            val target = viewModel.prepareCameraCaptureTarget(type) ?: return@launchWithCameraPermission
            pendingCapture = Triple(target.first, target.second, type)
            val uri = FileProvider.getUriForFile(context, authority, target.first)
            if (type == MediaType.PHOTO) {
                photoLauncher.launch(uri)
            } else {
                videoLauncher.launch(uri)
            }
        }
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
        SectionCard(
            title = "Capture Photos & Video Clips",
            subtitle = "Tag shots for datasheets, assembly steps, and marketing reels"
        ) {
            Text("Capture Role", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CaptureRole.entries.forEach { role ->
                    FilterChip(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        label = { Text(role.displayName) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = nextCaption,
                onValueChange = { nextCaption = it },
                label = { Text("Caption for next capture/import (optional)") },
                placeholder = { Text("e.g. Front enclosure hero shot under bench LED") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { startCameraCapture(MediaType.PHOTO) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Photo")
                }
                Button(
                    onClick = { startCameraCapture(MediaType.VIDEO) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Clip")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { importImageLauncher.launch(arrayOf("image/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Image")
                }
                OutlinedButton(
                    onClick = { importVideoLauncher.launch(arrayOf("video/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Video")
                }
            }
        }

        SectionCard(
            title = "Project Media Library (${project.mediaAssets.size})",
            subtitle = "Stored locally inside this build's private folder and bundled in ZIP exports"
        ) {
            if (project.mediaAssets.isEmpty()) {
                Text(
                    text = "No photos, video clips, or schematic images attached yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                project.mediaAssets.sortedBy { it.stepNumber }.forEachIndexed { idx, asset ->
                    MediaAssetRow(
                        asset = asset,
                        file = viewModel.repository.resolveMediaFile(asset.relativePath),
                        onOpenExternal = { file ->
                            val uri = FileProvider.getUriForFile(context, authority, file)
                            val mime = if (asset.type == MediaType.VIDEO) "video/*" else "image/*"
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, mime)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        onEdit = { editingAsset = asset },
                        onDelete = { viewModel.deleteMediaAsset(asset.id) }
                    )
                    if (idx < project.mediaAssets.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    val activeEdit = editingAsset
    if (activeEdit != null) {
        EditMediaAssetDialog(
            asset = activeEdit,
            onDismiss = { editingAsset = null },
            onSave = { role, caption, step ->
                editingAsset = null
                viewModel.updateMediaAsset(activeEdit.id, role, caption, step)
            }
        )
    }
}

@Composable
private fun MediaAssetRow(
    asset: MediaAsset,
    file: File?,
    onOpenExternal: (File) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LocalMediaThumbnail(
            file = file,
            type = asset.type,
            modifier = Modifier.size(width = 88.dp, height = 66.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                    label = asset.role.displayName,
                    containerColor = when (asset.type) {
                        MediaType.VIDEO -> BuildMakerColors.AccentAmber
                        MediaType.SCHEMATIC_IMAGE -> BuildMakerColors.BlueprintNavy
                        MediaType.PHOTO -> BuildMakerColors.BlueprintTeal
                    }
                )
                Text(
                    text = "Step ${asset.stepNumber}",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = asset.caption.ifBlank { asset.type.displayName },
                style = MaterialTheme.typography.bodyMedium
            )
            val sizeKb = asset.sizeBytes / 1024.0
            val dur = asset.durationMs?.let { String.format(Locale.US, " • %.1fs", it / 1000.0) } ?: ""
            Text(
                text = String.format(Locale.US, "%.1f KB%s", sizeKb, dur),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit role or caption")
        }
        if (file != null && file.exists()) {
            IconButton(onClick = { onOpenExternal(file) }) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open media")
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete media")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditMediaAssetDialog(
    asset: MediaAsset,
    onDismiss: () -> Unit,
    onSave: (role: CaptureRole, caption: String, stepNumber: Int) -> Unit
) {
    var role by remember(asset.id) { mutableStateOf(asset.role) }
    var caption by remember(asset.id) { mutableStateOf(asset.caption) }
    var stepText by remember(asset.id) { mutableStateOf(asset.stepNumber.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Media Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Capture Role", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CaptureRole.entries.forEach { candidate ->
                        FilterChip(
                            selected = role == candidate,
                            onClick = { role = candidate },
                            label = { Text(candidate.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stepText,
                    onValueChange = { stepText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Assembly / Datasheet Step #") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(role, caption, stepText.toIntOrNull() ?: asset.stepNumber) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
