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

    @Test
    fun heroDeathDuringCombatRespawnsInTownWithoutConcurrentModificationException() {
        val fragileHero = LootGenerator.createNewHero("Glass", HeroClass.SORCERESS, hardcore = false)
            .copy(currentHp = 1.0, currentZoneId = "act4_chaos")
        val engine = GameEngine(fragileHero, Random(99))
        // Walk toward nearest enemy via joystick input and simulate combat ticks until hero dies and respawns safely in Act IV Town
        val snap0 = engine.tick(0.05)
        val firstMonster = snap0.monsters.firstOrNull { it.alive }
        assertNotNull(firstMonster)

        var respawnedInTown = false
        for (i in 0 until 600) {
            val target = engine.tick(0.05)
            if (target.dungeon.zone.id == "act4_town") {
                respawnedInTown = true
                break
            }
            val foe = target.monsters.firstOrNull { it.alive }
            if (foe != null) {
                // Convert desired world delta (dx, dy) to isometric screen joystick vector (sx, sy)
                val dx = foe.x - target.playerX
                val dy = foe.y - target.playerY
                val sx = (dx - dy)
                val sy = (dx + dy) * 0.5
                val len = kotlin.math.hypot(sx, sy).coerceAtLeast(1e-4)
                engine.setJoystickVector(sx / len, sy / len)
            }
        }
        assertTrue("Expected softcore hero to die and respawn cleanly in act4_town without crashing", respawnedInTown)
        assertTrue(engine.hero.alive)
        assertTrue(engine.hero.currentHp > 10.0)
    }

    @Test
    fun tappingEmptyGroundDoesNotCauseAutonomousMovementAndStopHaltsVelocity() {
        val hero = LootGenerator.createNewHero("Valkyrie", HeroClass.AMAZON, hardcore = false)
        val engine = GameEngine(hero, Random(7))
        engine.travelToZone("act1_blood_moor")

        val startX = engine.playerX
        val startY = engine.playerY
        // Tapping empty ground far away must NOT trigger autonomous walking
        engine.setTapDestination(startX + 8.0, startY + 8.0)
        repeat(20) { engine.tick(0.05) }
        assertEquals(startX, engine.playerX, 1e-6)
        assertEquals(startY, engine.playerY, 1e-6)

        // Sub-deadzone joystick noise must not move hero
        engine.setJoystickVector(0.03, -0.04)
        repeat(10) { engine.tick(0.05) }
        assertEquals(startX, engine.playerX, 1e-6)
        assertEquals(startY, engine.playerY, 1e-6)

        // Active joystick moves hero, and stopMovement() halts immediately with zero drift
        engine.setJoystickVector(1.0, 0.0)
        repeat(6) { engine.tick(0.05) }
        val movedX = engine.playerX
        val movedY = engine.playerY
        assertTrue(movedX != startX || movedY != startY)

        engine.stopMovement()
        repeat(20) { engine.tick(0.05) }
        assertEquals(movedX, engine.playerX, 1e-6)
        assertEquals(movedY, engine.playerY, 1e-6)
    }
}
