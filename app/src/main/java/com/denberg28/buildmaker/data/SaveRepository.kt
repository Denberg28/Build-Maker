package com.denberg28.buildmaker.data

import com.denberg28.buildmaker.model.AccountSaveStore
import com.denberg28.buildmaker.model.CURRENT_SAVE_SCHEMA_VERSION
import com.denberg28.buildmaker.model.HeroSave
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

// Storage — Local-only atomic account persistence with corrupt-file quarantine
// Stores all heroes and shared stash under filesDir/ashen_sanctuary/account.json.
data class LoadAccountResult(
    val store: AccountSaveStore,
    val recoveryNotice: String? = null
)

class SaveRepository(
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

    private val lock = Any()

    fun loadAccount(): LoadAccountResult = synchronized(lock) {
        ensureDirectories()
        if (!storeFile.exists()) {
            return LoadAccountResult(AccountSaveStore())
        }
        val raw = try {
            storeFile.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            return LoadAccountResult(
                store = AccountSaveStore(),
                recoveryNotice = "Could not read save file (${e.message}). Started fresh roster."
            )
        }
        return try {
            val decoded = json.decodeFromString(AccountSaveStore.serializer(), raw)
            val sorted = decoded.copy(characters = decoded.characters.sortedByDescending { it.updatedAtMs })
            LoadAccountResult(sorted)
        } catch (e: Exception) {
            val quarantine = File(rootDir, "account.corrupt.${System.currentTimeMillis()}.json")
            runCatching {
                storeFile.copyTo(quarantine, overwrite = true)
                storeFile.delete()
            }
            LoadAccountResult(
                store = AccountSaveStore(),
                recoveryNotice = "Recovered from corrupted save file (quarantined to ${quarantine.name})."
            )
        }
    }

    fun saveAccount(store: AccountSaveStore): AccountSaveStore = synchronized(lock) {
        ensureDirectories()
        val stamped = store.copy(
            schemaVersion = CURRENT_SAVE_SCHEMA_VERSION,
            characters = store.characters.sortedByDescending { it.updatedAtMs }
        )
        persistAtomic(stamped)
        stamped
    }

    fun upsertHero(hero: HeroSave): AccountSaveStore = synchronized(lock) {
        val current = loadAccount().store
        val updatedHero = hero.copy(updatedAtMs = System.currentTimeMillis())
        val list = current.characters.toMutableList()
        val idx = list.indexOfFirst { it.id == updatedHero.id }
        if (idx >= 0) list[idx] = updatedHero else list.add(0, updatedHero)
        saveAccount(current.copy(characters = list))
    }

    fun deleteHero(heroId: String): AccountSaveStore = synchronized(lock) {
        val current = loadAccount().store
        saveAccount(current.copy(characters = current.characters.filterNot { it.id == heroId }))
    }

    // Export / Import single Hero Build JSON (bounded to prevent OOM on malformed input)
    fun exportHeroJson(hero: HeroSave): String = json.encodeToString(HeroSave.serializer(), hero)

    fun parseImportedHeroJson(rawJson: String): Result<HeroSave> {
        if (rawJson.length > MAX_IMPORT_JSON_BYTES) {
            return Result.failure(IllegalArgumentException("Hero backup JSON exceeds ${MAX_IMPORT_JSON_BYTES / 1024} KB safety cap."))
        }
        return runCatching {
            val hero = json.decodeFromString(HeroSave.serializer(), rawJson)
            require(hero.name.isNotBlank()) { "Hero name cannot be blank." }
            hero.copy(
                id = "imp_${System.currentTimeMillis().toString().takeLast(8)}",
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    private fun persistAtomic(store: AccountSaveStore) {
        val payload = json.encodeToString(AccountSaveStore.serializer(), store)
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

    private fun ensureDirectories() {
        if (!rootDir.exists()) rootDir.mkdirs()
    }

    companion object {
        const val STORE_FILENAME = "account.json"
        const val MAX_IMPORT_JSON_BYTES = 512_000
    }
}
