package com.denberg28.buildmaker.data

import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CURRENT_SCHEMA_VERSION
import com.denberg28.buildmaker.model.ProjectCatalogStore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

// Storage — Local-only project persistence and media file management
// Owns all reads/writes under rootDir (filesDir/build_maker on Android, temp dir in JVM tests).
// Uses atomic temp-file replacement and corrupt-store quarantine so power loss never bricks the app.
data class LoadCatalogResult(
    val projects: List<BuildProject>,
    val recoveryNotice: String? = null
)

class LocalProjectRepository(
    val rootDir: File
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val storeFile: File
        get() = File(rootDir, STORE_FILENAME)

    private val tempStoreFile: File
        get() = File(rootDir, "$STORE_FILENAME.tmp")

    private val mediaRootDir: File
        get() = File(rootDir, MEDIA_DIRNAME)

    private val lock = Any()

    fun loadAll(): LoadCatalogResult = synchronized(lock) {
        ensureDirectories()
        if (!storeFile.exists()) {
            return LoadCatalogResult(emptyList())
        }

        val raw = try {
            storeFile.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            return LoadCatalogResult(
                projects = emptyList(),
                recoveryNotice = "Could not read local catalog (${e.message}). Started empty catalog."
            )
        }

        return try {
            val catalog = json.decodeFromString(ProjectCatalogStore.serializer(), raw)
            LoadCatalogResult(catalog.projects.sortedByDescending { it.updatedAtMs })
        } catch (e: Exception) {
            val quarantine = File(rootDir, "projects.corrupt.${System.currentTimeMillis()}.json")
            runCatching {
                storeFile.copyTo(quarantine, overwrite = true)
                storeFile.delete()
            }
            LoadCatalogResult(
                projects = emptyList(),
                recoveryNotice = "Recovered from corrupted local store (quarantined to ${quarantine.name})."
            )
        }
    }

    fun upsertProject(project: BuildProject): List<BuildProject> = synchronized(lock) {
        val current = loadAll().projects.toMutableList()
        val updated = project.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            updatedAtMs = System.currentTimeMillis()
        )
        val index = current.indexOfFirst { it.id == updated.id }
        if (index >= 0) {
            current[index] = updated
        } else {
            current.add(0, updated)
        }
        val sorted = current.sortedByDescending { it.updatedAtMs }
        persistAtomic(sorted)
        sorted
    }

    fun deleteProject(projectId: String): List<BuildProject> = synchronized(lock) {
        val remaining = loadAll().projects.filterNot { it.id == projectId }
        persistAtomic(remaining)
        val projectMediaDir = projectMediaDir(projectId)
        if (projectMediaDir.exists()) {
            projectMediaDir.deleteRecursively()
        }
        remaining
    }

    fun allocateMediaFile(projectId: String, prefix: String, extension: String): Pair<File, String> {
        ensureDirectories()
        val safeExt = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "bin" }
        val safePrefix = prefix.lowercase().replace(Regex("[^a-z0-9_-]"), "").ifBlank { "asset" }
        val dir = projectMediaDir(projectId).apply { mkdirs() }
        val filename = "${safePrefix}_${System.currentTimeMillis()}.$safeExt"
        val file = File(dir, filename)
        val relativePath = "$MEDIA_DIRNAME/${sanitizeId(projectId)}/$filename"
        return file to relativePath
    }

    fun importMediaStream(
        projectId: String,
        prefix: String,
        extension: String,
        input: InputStream,
        maxBytes: Long = MAX_IMPORT_MEDIA_BYTES
    ): Pair<File, String> {
        val (target, relPath) = allocateMediaFile(projectId, prefix, extension)
        var totalBytes = 0L
        try {
            target.outputStream().use { out ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    totalBytes += read
                    if (totalBytes > maxBytes) {
                        throw IllegalArgumentException(
                            "Media file exceeds ${maxBytes / (1024 * 1024)} MB local safety cap."
                        )
                    }
                    out.write(buffer, 0, read)
                }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return target to relPath
    }

    fun resolveMediaFile(relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..")) return null
        val candidate = File(rootDir, relativePath).canonicalFile
        val rootCanonical = rootDir.canonicalFile
        return if (candidate.path.startsWith(rootCanonical.path + File.separator)) {
            candidate
        } else {
            null
        }
    }

    fun deleteMediaFile(relativePath: String) {
        resolveMediaFile(relativePath)?.takeIf { it.exists() }?.delete()
    }

    fun encodeProjectJson(project: BuildProject): String {
        return json.encodeToString(project)
    }

    private fun persistAtomic(projects: List<BuildProject>) {
        ensureDirectories()
        val payload = json.encodeToString(
            ProjectCatalogStore(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                projects = projects
            )
        )
        tempStoreFile.writeText(payload, Charsets.UTF_8)
        try {
            Files.move(
                tempStoreFile.toPath(),
                storeFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: Exception) {
            Files.move(
                tempStoreFile.toPath(),
                storeFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }

    private fun projectMediaDir(projectId: String): File =
        File(mediaRootDir, sanitizeId(projectId))

    private fun sanitizeId(id: String): String =
        id.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "default" }

    private fun ensureDirectories() {
        if (!rootDir.exists()) rootDir.mkdirs()
        if (!mediaRootDir.exists()) mediaRootDir.mkdirs()
    }

    companion object {
        const val STORE_FILENAME = "projects.json"
        const val MEDIA_DIRNAME = "media"

        // Storage — Safety cap per imported media asset (100 MB) to protect low-storage devices
        const val MAX_IMPORT_MEDIA_BYTES = 100L * 1024L * 1024L
    }
}
