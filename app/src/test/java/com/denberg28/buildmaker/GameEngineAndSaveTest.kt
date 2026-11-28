package com.denberg28.buildmaker

import com.denberg28.buildmaker.data.SaveRepository
import com.denberg28.buildmaker.domain.GameEngine
import com.denberg28.buildmaker.domain.LootGenerator
import com.denberg28.buildmaker.model.HeroClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

class GameEngineAndSaveTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun engineSimulatesMovementSkillCastingTownPortalAndSummons() {
        val necro = LootGenerator.createNewHero("Xul", HeroClass.NECROMANCER, false)
        val engine = GameEngine(necro, Random(11))
        engine.travelToZone("act1_blood_moor")

        val startX = engine.playerX
        engine.setJoystickVector(1.0, 0.0)
        repeat(10) { engine.tick(0.05) }
        assertTrue(engine.playerX != startX || engine.playerY != engine.dungeon.spawnY)

        // Cast Raise Skeleton summon
        val summoned = engine.castSkill("nec_raise_skeleton")
        assertTrue(summoned)
        val snap = engine.tick(0.05)
        assertTrue(snap.minions.any { it.kind == "skeleton" })

        // Open Town Portal back to Act I Town and return to Blood Moor
        val scrollsBefore = engine.hero.tpScrolls
        assertTrue(engine.openTownPortal())
        assertEquals("act1_town", engine.dungeon.zone.id)
        assertEquals(scrollsBefore - 1, engine.hero.tpScrolls)

        assertTrue(engine.openTownPortal())
        assertEquals("act1_blood_moor", engine.dungeon.zone.id)
    }

    @Test
    fun saveRepositoryPersistsAtomicallyQuarantinesCorruptJsonAndImportsHero() {
        val repo = SaveRepository(tempFolder.newFolder("sanctuary_save"))
        val paladin = LootGenerator.createNewHero("Uther", HeroClass.PALADIN, hardcore = true)
        repo.upsertHero(paladin)

        val reloaded = repo.loadAccount()
        assertEquals(1, reloaded.store.characters.size)
        assertEquals("Uther", reloaded.store.characters.first().name)
        assertTrue(reloaded.store.characters.first().hardcore)

        // Export & import hero build JSON round-trip
        val exported = repo.exportHeroJson(paladin)
        val imported = repo.parseImportedHeroJson(exported)
        assertTrue(imported.isSuccess)
        assertEquals("Uther", imported.getOrThrow().name)

        // Oversized payload is rejected safely
        val oversized = repo.parseImportedHeroJson(" ".repeat(SaveRepository.MAX_IMPORT_JSON_BYTES + 10))
        assertFalse(oversized.isSuccess)

        // Corrupt account.json is quarantined and recovers cleanly
        File(repo.rootDir, SaveRepository.STORE_FILENAME).writeText("{ corrupted_json !!!")
        val recovered = repo.loadAccount()
        assertNotNull(recovered.recoveryNotice)
        assertTrue(recovered.store.characters.isEmpty())
        assertTrue(repo.rootDir.listFiles()?.any { it.name.startsWith("account.corrupt.") } == true)
    }
}
