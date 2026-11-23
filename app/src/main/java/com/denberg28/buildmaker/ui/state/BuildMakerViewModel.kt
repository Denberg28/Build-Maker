package com.denberg28.buildmaker.ui.state

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.denberg28.buildmaker.BuildMakerApp
import com.denberg28.buildmaker.data.BuildPackBundler
import com.denberg28.buildmaker.data.ExportArtifacts
import com.denberg28.buildmaker.data.SampleProjectFactory
import com.denberg28.buildmaker.domain.ProjectImportResult
import com.denberg28.buildmaker.domain.ProjectWorkflowHelper
import com.denberg28.buildmaker.domain.ProjectWorkflowLimits
import com.denberg28.buildmaker.domain.TelemetryParseResult
import com.denberg28.buildmaker.domain.TelemetryParser
import com.denberg28.buildmaker.hardware.DeviceSensorMonitor
import com.denberg28.buildmaker.hardware.Esp32TelemetryClient
import com.denberg28.buildmaker.hardware.LiveAndroidSensors
import com.denberg28.buildmaker.model.BomItem
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.ComponentCatalog
import com.denberg28.buildmaker.model.ComponentTemplate
import com.denberg28.buildmaker.model.MediaAsset
import com.denberg28.buildmaker.model.MediaType
import com.denberg28.buildmaker.model.ProductCategory
import com.denberg28.buildmaker.model.ProjectStatus
import com.denberg28.buildmaker.model.SignalType
import com.denberg28.buildmaker.model.SpecEntry
import com.denberg28.buildmaker.model.TelemetrySource
import com.denberg28.buildmaker.model.WireConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// State — Single authoritative UI state owner for Build Maker
// All local persistence, media imports, ESP32 network fetches, and PDF/ZIP generation run on Dispatchers.IO.
enum class WorkspaceTab(val label: String) {
    OVERVIEW("Data & BOM"),
    MEDIA("Capture"),
    SCHEMATIC("Schematic"),
    HARDWARE("Hardware"),
    EXPORT("Export")
}

data class BuildMakerUiState(
    val projects: List<BuildProject> = emptyList(),
    val selectedProjectId: String? = null,
    val activeTab: WorkspaceTab = WorkspaceTab.OVERVIEW,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isBusyHardware: Boolean = false,
    val isExporting: Boolean = false,
    val lastExport: ExportArtifacts? = null,
    val statusMessage: String? = null
) {
    val activeProject: BuildProject?
        get() = projects.firstOrNull { it.id == selectedProjectId }

    val filteredProjects: List<BuildProject>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return projects
            return projects.filter { p ->
                p.title.contains(q, ignoreCase = true) ||
                    p.sku.contains(q, ignoreCase = true) ||
                    p.category.displayName.contains(q, ignoreCase = true) ||
                    p.tagline.contains(q, ignoreCase = true)
            }
        }
}

class BuildMakerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BuildMakerApp
    val repository = app.repository
    private val bundler = BuildPackBundler(application, repository)
    private val sensorMonitor = DeviceSensorMonitor(application)

    private val _uiState = MutableStateFlow(BuildMakerUiState())
    val uiState: StateFlow<BuildMakerUiState> = _uiState.asStateFlow()
    val liveSensors: StateFlow<LiveAndroidSensors> = sensorMonitor.state

    init {
        loadCatalog()
    }

    override fun onCleared() {
        sensorMonitor.stop()
        super.onCleared()
    }

    fun startAndroidSensors() = sensorMonitor.start()
    fun stopAndroidSensors() = sensorMonitor.stop()

    fun dismissStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectProject(projectId: String?) {
        if (projectId == null) {
            sensorMonitor.stop()
        }
        _uiState.update {
            it.copy(
                selectedProjectId = projectId,
                activeTab = WorkspaceTab.OVERVIEW,
                lastExport = null
            )
        }
    }

    fun selectTab(tab: WorkspaceTab) {
        if (tab != WorkspaceTab.HARDWARE) {
            sensorMonitor.stop()
        }
        _uiState.update { it.copy(activeTab = tab) }
    }

    private fun loadCatalog() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.loadAll() }
            _uiState.update {
                it.copy(
                    projects = result.projects,
                    isLoading = false,
                    statusMessage = result.recoveryNotice
                )
            }
        }
    }

    fun createProject(title: String, sku: String, category: ProductCategory) {
        val cleanTitle = title.trim().ifBlank { "Untitled Build" }
        val newProject = BuildProject(
            title = cleanTitle,
            sku = sku.trim(),
            category = category
        )
        persistProject(newProject, openAfterSave = true, message = "Created '$cleanTitle'.")
    }

    fun loadSampleProject() {
        val sample = SampleProjectFactory.createSampleProject()
        persistProject(sample, openAfterSave = true, message = "Loaded sample ESP32-C3 project.")
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val remaining = withContext(Dispatchers.IO) { repository.deleteProject(projectId) }
            _uiState.update { state ->
                state.copy(
                    projects = remaining,
                    selectedProjectId = if (state.selectedProjectId == projectId) null else state.selectedProjectId,
                    statusMessage = "Deleted project and local media."
                )
            }
        }
    }

    fun cloneProject(projectId: String) {
        val source = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val cloned = ProjectWorkflowHelper.cloneForNewRevision(source)
        persistProject(
            cloned,
            openAfterSave = true,
            message = "Cloned '${source.title}' as ${cloned.revision}."
        )
    }

    fun importProjectJsonUri(uri: Uri) {
        viewModelScope.launch {
            val rawResult = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = app.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Unable to open selected file.")
                    stream.use { input ->
                        val max = ProjectWorkflowLimits.MAX_IMPORT_JSON_BYTES
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var total = 0
                        while (true) {
                            val read = input.read(buf)
                            if (read < 0) break
                            total += read
                            if (total > max) {
                                throw IllegalArgumentException("JSON file exceeds ${max / 1024} KB limit.")
                            }
                            out.write(buf, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                }
            }
            rawResult.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Import failed: ${err.message}") }
                return@launch
            }
            when (val parsed = ProjectWorkflowHelper.parseImportedProjectJson(rawResult.getOrThrow())) {
                is ProjectImportResult.Success -> {
                    val note = if (parsed.droppedMediaCount > 0) {
                        "Imported '${parsed.project.title}' (${parsed.droppedMediaCount} media link(s) skipped — re-attach from ZIP if needed)."
                    } else {
                        "Imported '${parsed.project.title}' (${parsed.project.revision})."
                    }
                    persistProject(parsed.project, openAfterSave = true, message = note)
                }
                is ProjectImportResult.Failure -> {
                    _uiState.update { it.copy(statusMessage = parsed.reason) }
                }
            }
        }
    }

    fun updateActiveProject(
        message: String? = null,
        transform: (BuildProject) -> BuildProject
    ) {
        val current = _uiState.value.activeProject ?: return
        persistProject(transform(current), openAfterSave = false, message = message)
    }

    fun updateProjectMetadata(
        title: String,
        sku: String,
        revision: String,
        category: ProductCategory,
        status: ProjectStatus,
        tagline: String,
        targetAudience: String,
        summary: String
    ) {
        updateActiveProject(message = "Saved product details.") { p ->
            p.copy(
                title = title.trim().ifBlank { p.title },
                sku = sku.trim(),
                revision = revision.trim().ifBlank { "Rev A" },
                category = category,
                status = status,
                tagline = tagline.trim(),
                targetAudience = targetAudience.trim(),
                summary = summary.trim()
            )
        }
    }

    fun addHighlight(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        updateActiveProject { p -> p.copy(highlights = p.highlights + trimmed) }
    }

    fun removeHighlight(index: Int) {
        updateActiveProject { p ->
            p.copy(highlights = p.highlights.filterIndexed { i, _ -> i != index })
        }
    }

    fun addSpec(label: String, value: String, unit: String) {
        if (label.isBlank() || value.isBlank()) return
        updateActiveProject { p ->
            p.copy(specs = p.specs + SpecEntry(label = label.trim(), value = value.trim(), unit = unit.trim()))
        }
    }

    fun removeSpec(specId: String) {
        updateActiveProject { p -> p.copy(specs = p.specs.filterNot { it.id == specId }) }
    }

    fun addBomItem(name: String, partNumber: String, qty: Int, unitCostUsd: Double, notes: String) {
        if (name.isBlank()) return
        val item = BomItem(
            name = name.trim(),
            partNumber = partNumber.trim(),
            quantity = qty.coerceAtLeast(1),
            unitCostUsd = unitCostUsd.coerceAtLeast(0.0),
            notes = notes.trim()
        )
        updateActiveProject { p -> p.copy(bomItems = p.bomItems + item) }
    }

    fun removeBomItem(itemId: String) {
        updateActiveProject { p -> p.copy(bomItems = p.bomItems.filterNot { it.id == itemId }) }
    }

    // Capture — Allocate file in project media folder for camera Photo / Video capture
    fun prepareCameraCaptureTarget(type: MediaType): Pair<File, String>? {
        val projectId = _uiState.value.activeProject?.id ?: return null
        val (prefix, ext) = when (type) {
            MediaType.PHOTO -> "photo" to "jpg"
            MediaType.VIDEO -> "clip" to "mp4"
            MediaType.SCHEMATIC_IMAGE -> "schematic" to "png"
        }
        return repository.allocateMediaFile(projectId, prefix, ext)
    }

    fun registerCapturedMedia(
        file: File,
        relativePath: String,
        type: MediaType,
        role: CaptureRole,
        caption: String
    ) {
        viewModelScope.launch {
            if (!file.exists() || file.length() == 0L) {
                file.delete()
                _uiState.update { it.copy(statusMessage = "Capture canceled or empty.") }
                return@launch
            }
            val durationMs = if (type == MediaType.VIDEO) {
                withContext(Dispatchers.IO) { readVideoDurationMs(file) }
            } else {
                null
            }
            val current = _uiState.value.activeProject ?: return@launch
            val asset = MediaAsset(
                type = type,
                role = role,
                relativePath = relativePath,
                caption = caption.trim(),
                stepNumber = current.mediaAssets.size + 1,
                sizeBytes = file.length(),
                durationMs = durationMs
            )
            persistProject(
                current.copy(mediaAssets = current.mediaAssets + asset),
                openAfterSave = false,
                message = "Saved ${type.displayName.lowercase()} (${role.displayName})."
            )
        }
    }

    fun importMediaUri(uri: Uri, type: MediaType, role: CaptureRole, caption: String) {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = app.contentResolver.getType(uri).orEmpty()
                    val ext = when {
                        mime.contains("png") -> "png"
                        mime.contains("svg") -> "svg"
                        mime.contains("webp") -> "webp"
                        mime.contains("mp4") || type == MediaType.VIDEO -> "mp4"
                        else -> "jpg"
                    }
                    val prefix = when (type) {
                        MediaType.PHOTO -> "img"
                        MediaType.VIDEO -> "vid"
                        MediaType.SCHEMATIC_IMAGE -> "schem"
                    }
                    val input = app.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Unable to open selected document.")
                    val (file, relPath) = input.use {
                        repository.importMediaStream(project.id, prefix, ext, it)
                    }
                    val durationMs = if (type == MediaType.VIDEO) readVideoDurationMs(file) else null
                    MediaAsset(
                        type = type,
                        role = role,
                        relativePath = relPath,
                        caption = caption.trim(),
                        stepNumber = project.mediaAssets.size + 1,
                        sizeBytes = file.length(),
                        durationMs = durationMs
                    )
                }
            }

            result.onSuccess { asset ->
                updateActiveProject(message = "Imported ${type.displayName.lowercase()}.") { p ->
                    p.copy(mediaAssets = p.mediaAssets + asset)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Import failed: ${err.message}") }
            }
        }
    }

    fun updateMediaAsset(assetId: String, role: CaptureRole, caption: String, stepNumber: Int) {
        updateActiveProject { p ->
            p.copy(
                mediaAssets = p.mediaAssets.map { asset ->
                    if (asset.id == assetId) {
                        asset.copy(
                            role = role,
                            caption = caption.trim(),
                            stepNumber = stepNumber.coerceAtLeast(1)
                        )
                    } else {
                        asset
                    }
                }
            )
        }
    }

    fun deleteMediaAsset(assetId: String) {
        val project = _uiState.value.activeProject ?: return
        val target = project.mediaAssets.firstOrNull { it.id == assetId } ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteMediaFile(target.relativePath) }
            updateActiveProject(message = "Removed media asset.") { p ->
                p.copy(mediaAssets = p.mediaAssets.filterNot { it.id == assetId })
            }
        }
    }

    // Schematic — Add, move, wire, and remove modules
    fun addSchematicNode(template: ComponentTemplate, customLabel: String) {
        val project = _uiState.value.activeProject ?: return
        val count = project.schematic.nodes.size
        val col = count % 2
        val row = count / 2
        val node = ComponentCatalog.instantiate(
            template = template,
            x = 40f + col * 300f,
            y = 60f + row * 210f,
            customLabel = customLabel
        )
        updateActiveProject(message = "Added ${node.label} to schematic.") { p ->
            p.copy(schematic = p.schematic.copy(nodes = p.schematic.nodes + node))
        }
    }

    fun moveSchematicNode(nodeId: String, newX: Float, newY: Float) {
        val clampedX = newX.coerceIn(10f, 1400f)
        val clampedY = newY.coerceIn(40f, 1200f)
        updateActiveProject { p ->
            p.copy(
                schematic = p.schematic.copy(
                    nodes = p.schematic.nodes.map { n ->
                        if (n.id == nodeId) n.copy(x = clampedX, y = clampedY) else n
                    }
                )
            )
        }
    }

    fun removeSchematicNode(nodeId: String) {
        updateActiveProject(message = "Removed module and connected wires.") { p ->
            p.copy(
                schematic = p.schematic.copy(
                    nodes = p.schematic.nodes.filterNot { it.id == nodeId },
                    wires = p.schematic.wires.filterNot { it.fromNodeId == nodeId || it.toNodeId == nodeId }
                )
            )
        }
    }

    fun addWireConnection(
        fromNodeId: String,
        fromPinId: String,
        toNodeId: String,
        toPinId: String,
        signalType: SignalType,
        wireColor: String,
        wireGauge: String,
        notes: String
    ) {
        val wire = WireConnection(
            fromNodeId = fromNodeId,
            fromPinId = fromPinId,
            toNodeId = toNodeId,
            toPinId = toPinId,
            signalType = signalType,
            wireColor = wireColor.trim().ifBlank { signalType.defaultColorName },
            wireGauge = wireGauge.trim().ifBlank { "24 AWG" },
            notes = notes.trim()
        )
        updateActiveProject(message = "Added wire connection.") { p ->
            p.copy(schematic = p.schematic.copy(wires = p.schematic.wires + wire))
        }
    }

    fun removeWireConnection(wireId: String) {
        updateActiveProject { p ->
            p.copy(schematic = p.schematic.copy(wires = p.schematic.wires.filterNot { it.id == wireId }))
        }
    }

    fun updateSchematicNotes(notes: String) {
        updateActiveProject(message = "Saved schematic notes.") { p ->
            p.copy(schematic = p.schematic.copy(notes = notes.trim()))
        }
    }

    fun autoArrangeSchematic() {
        updateActiveProject(message = "Auto-arranged modules into 2-column grid.") { p ->
            ProjectWorkflowHelper.autoArrangeSchematic(p)
        }
    }

    fun syncSchematicModulesToBom() {
        val current = _uiState.value.activeProject ?: return
        val synced = ProjectWorkflowHelper.syncSchematicToBom(current)
        if (synced.addedCount == 0) {
            _uiState.update { it.copy(statusMessage = "All placed catalog modules are already in the BOM.") }
        } else {
            persistProject(
                synced.project,
                openAfterSave = false,
                message = "Added ${synced.addedCount} schematic module(s) to BOM."
            )
        }
    }

    // Hardware — Capture on-device Android sensors or read-only ESP32 telemetry
    fun captureAndroidSensorSnapshot(notes: String) {
        val snapshot = sensorMonitor.buildSnapshot(notes)
        if (snapshot == null) {
            _uiState.update { it.copy(statusMessage = "No live sensor readings received yet. Start sensor monitor first.") }
            return
        }
        updateActiveProject(message = "Saved Android sensor snapshot (${snapshot.readings.size} values).") { p ->
            p.copy(telemetrySnapshots = listOf(snapshot) + p.telemetrySnapshots)
        }
    }

    fun fetchEsp32Telemetry(endpointUrl: String) {
        val trimmed = endpointUrl.trim()
        val project = _uiState.value.activeProject ?: return
        _uiState.update { it.copy(isBusyHardware = true, statusMessage = null) }
        viewModelScope.launch {
            val result = Esp32TelemetryClient.fetchSnapshot(trimmed)
            _uiState.update { it.copy(isBusyHardware = false) }
            when (result) {
                is TelemetryParseResult.Success -> {
                    persistProject(
                        project.copy(
                            esp32Endpoint = trimmed,
                            telemetrySnapshots = listOf(result.snapshot) + project.telemetrySnapshots
                        ),
                        openAfterSave = false,
                        message = "Captured ESP32 telemetry from ${result.snapshot.deviceLabel}."
                    )
                }
                is TelemetryParseResult.Failure -> {
                    _uiState.update { it.copy(statusMessage = result.reason) }
                }
            }
        }
    }

    fun importSerialTelemetryJson(rawJson: String) {
        when (val parsed = TelemetryParser.parseJson(rawJson, TelemetrySource.SERIAL_JSON)) {
            is TelemetryParseResult.Success -> {
                updateActiveProject(message = "Imported JSON snapshot from ${parsed.snapshot.deviceLabel}.") { p ->
                    p.copy(telemetrySnapshots = listOf(parsed.snapshot) + p.telemetrySnapshots)
                }
            }
            is TelemetryParseResult.Failure -> {
                _uiState.update { it.copy(statusMessage = parsed.reason) }
            }
        }
    }

    fun removeTelemetrySnapshot(snapshotId: String) {
        updateActiveProject { p ->
            p.copy(telemetrySnapshots = p.telemetrySnapshots.filterNot { it.id == snapshotId })
        }
    }

    // Export — Generate local PDF Datasheet + SVG + CSV + Markdown + ZIP Build Pack
    fun generateExportPack() {
        val project = _uiState.value.activeProject ?: return
        _uiState.update { it.copy(isExporting = true, statusMessage = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { bundler.generateBuildPack(project) }
            }
            result.onSuccess { artifacts ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExport = artifacts,
                        statusMessage = "Build Pack ready: PDF datasheet + ZIP bundle generated."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        statusMessage = "Export failed: ${err.message}"
                    )
                }
            }
        }
    }

    private fun persistProject(
        project: BuildProject,
        openAfterSave: Boolean,
        message: String?
    ) {
        viewModelScope.launch {
            val updatedList = withContext(Dispatchers.IO) { repository.upsertProject(project) }
            _uiState.update { state ->
                state.copy(
                    projects = updatedList,
                    selectedProjectId = if (openAfterSave) project.id else state.selectedProjectId,
                    statusMessage = message ?: state.statusMessage
                )
            }
        }
    }

    private fun readVideoDurationMs(file: File): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
