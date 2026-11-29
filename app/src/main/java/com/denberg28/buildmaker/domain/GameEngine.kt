package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.content.EliteModifier
import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.MonsterArchetype
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.content.SkillDefinition
import com.denberg28.buildmaker.content.SkillKind
import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.model.DamageType
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.QuestProgress
import com.denberg28.buildmaker.model.QuestStatus
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Audio — Discrete sound cues emitted by GameEngine for optional procedural playback
enum class SoundCue {
    MELEE_SWING,
    SPELL_CAST,
    MONSTER_HIT,
    MONSTER_DEATH,
    POTION_DRINK,
    LOOT_DROP,
    RUNE_OR_UNIQUE_DROP,
    GOLD_PICKUP,
    LEVEL_UP,
    PORTAL_OPEN,
    SHRINE_ACTIVATE,
    HERO_DEATH,
    FORGE_SUCCESS,
    FORGE_FAIL
}

enum class CurseType {
    AMPLIFY_DAMAGE,
    DECREPIFY,
    LIFE_TAP
}

data class ActiveMonster(
    val id: String,
    val archetype: MonsterArchetype,
    val displayName: String,
    val level: Int,
    var x: Double,
    var y: Double,
    var hp: Double,
    val maxHp: Double,
    val damageMin: Double,
    val damageMax: Double,
    val defense: Int,
    val xpReward: Long,
    val isChampion: Boolean,
    val isUniqueElite: Boolean,
    val modifiers: List<EliteModifier>,
    var attackCooldown: Double = 0.0,
    var bossSpecialCooldown: Double = 4.0,
    var chillTimer: Double = 0.0,
    var stunTimer: Double = 0.0,
    var poisonTimer: Double = 0.0,
    var poisonDps: Double = 0.0,
    var curse: CurseType? = null,
    var curseTimer: Double = 0.0,
    var alive: Boolean = true,
    var corpseAvailable: Boolean = false
)

data class ActiveMinion(
    val id: String,
    val name: String,
    val kind: String, // "skeleton", "golem", "valkyrie", "mercenary"
    var x: Double,
    var y: Double,
    var hp: Double,
    val maxHp: Double,
    val damageMin: Double,
    val damageMax: Double,
    val isRanged: Boolean = false,
    val colorHex: Long = 0xFFD6D3D1,
    var attackCooldown: Double = 0.0
)

data class ActiveProjectile(
    val id: String,
    val fromPlayer: Boolean,
    var x: Double,
    var y: Double,
    val vx: Double,
    val vy: Double,
    val damageMin: Double,
    val damageMax: Double,
    val damageType: DamageType,
    val colorHex: Long,
    val radius: Double = 0.45,
    val splashRadius: Double = 0.0,
    val piercing: Boolean = false,
    val spiralOriginX: Double = 0.0,
    val spiralOriginY: Double = 0.0,
    val isSpiralHammer: Boolean = false,
    var ageSec: Double = 0.0,
    val maxLifeSec: Double = 1.6,
    val hitMonsterIds: MutableSet<String> = mutableSetOf()
)

data class ActiveHazard(
    val id: String,
    val kind: String, // "meteor_pending", "fire_patch", "blizzard"
    val x: Double,
    val y: Double,
    val radius: Double,
    val damageMin: Double,
    val damageMax: Double,
    val damageType: DamageType,
    var remainingSec: Double,
    var tickTimer: Double = 0.0
)

data class GroundDrop(
    val id: String,
    val x: Double,
    val y: Double,
    val item: GameItem? = null,
    val goldAmount: Int = 0
)

data class VisualEffect(
    val id: String,
    val kind: String, // "slash", "ring", "lightning_arc", "explosion", "level_up", "portal_flash"
    val x: Double,
    val y: Double,
    val targetX: Double = x,
    val targetY: Double = y,
    val radius: Double = 1.8,
    val colorHex: Long,
    var ageSec: Double = 0.0,
    val durationSec: Double = 0.35
)

data class FloatingText(
    val id: String,
    val x: Double,
    val y: Double,
    val text: String,
    val colorHex: Long,
    var ageSec: Double = 0.0,
    val durationSec: Double = 0.95
)

data class ActiveBuffState(
    val battleOrdersSec: Double = 0.0,
    val battleOrdersMult: Double = 1.0,
    val shrineName: String? = null,
    val shrineSec: Double = 0.0,
    val shrineCombatAr: Int = 0,
    val shrineArmorPct: Int = 0,
    val shrineResist: Int = 0,
    val shrineXpMult: Double = 1.0,
    val shrineSkillBonus: Int = 0,
    val shrineManaMult: Double = 1.0
) {
    fun toHeroBuffs(): ActiveHeroBuffs = ActiveHeroBuffs(
        battleOrdersMultiplier = if (battleOrdersSec > 0.0) battleOrdersMult else 1.0,
        shrineCombatArBonus = if (shrineSec > 0.0) shrineCombatAr else 0,
        shrineArmorPct = if (shrineSec > 0.0) shrineArmorPct else 0,
        shrineResistBonus = if (shrineSec > 0.0) shrineResist else 0,
        shrineXpMultiplier = if (shrineSec > 0.0) shrineXpMult else 1.0,
        shrineSkillBonus = if (shrineSec > 0.0) shrineSkillBonus else 0,
        shrineManaRegenMultiplier = if (shrineSec > 0.0) shrineManaMult else 1.0
    )
}

enum class TownServiceRequest {
    CAIN, HEALER, BLACKSMITH, GAMBLER, MERCENARY, STASH, WAYPOINT
}

// Engine — Immutable frame snapshot consumed by Compose UI and IsometricArenaCanvas
data class WorldSnapshot(
    val hero: HeroSave,
    val derived: DerivedHeroStats,
    val dungeon: GeneratedDungeon,
    val playerX: Double,
    val playerY: Double,
    val facingAngle: Double,
    val isRunning: Boolean,
    val swingAnimProgress: Double,
    val walkAnimPhase: Double,
    val worldTimeSec: Double,
    val monsters: List<ActiveMonster>,
    val minions: List<ActiveMinion>,
    val projectiles: List<ActiveProjectile>,
    val hazards: List<ActiveHazard>,
    val props: List<WorldProp>,
    val groundDrops: List<GroundDrop>,
    val effects: List<VisualEffect>,
    val floatingTexts: List<FloatingText>,
    val exploredTiles: Set<Int>,
    val skillCooldowns: Map<String, Double>,
    val buffs: ActiveBuffState,
    val activeTownPortalReturnZoneId: String?,
    val statusBanner: String?,
    val pendingTownService: TownServiceRequest?,
    val soundCues: List<SoundCue>
)

// Engine — Real-time Diablo II ARPG combat, AI, loot, shrine, portal, and quest simulation
// Keep all simulation logic deterministic and free of Android framework dependencies.
class GameEngine(
    initialHero: HeroSave,
    private val rng: Random = Random.Default
) {
    var hero: HeroSave = initialHero
        private set

    var dungeon: GeneratedDungeon = generateZoneDungeon(initialHero.currentZoneId, initialHero.difficulty)
        private set

    var playerX: Double = dungeon.spawnX
        private set
    var playerY: Double = dungeon.spawnY
        private set
    var facingAngle: Double = 0.0
        private set
    var isRunning: Boolean = true

    private var moveInputX: Double = 0.0
    private var moveInputY: Double = 0.0
    private var tapTargetX: Double? = null
    private var tapTargetY: Double? = null
    private var swingTimer: Double = 0.0
    private var walkAnimPhase: Double = 0.0
    private var worldTimeSec: Double = 0.0
    private var zoneEpoch: Int = 0
    private var primaryCooldown: Double = 0.0
    private var playTimeAccumulator: Double = 0.0

    private val monsters = mutableListOf<ActiveMonster>()
    private val minions = mutableListOf<ActiveMinion>()
    private val projectiles = mutableListOf<ActiveProjectile>()
    private val hazards = mutableListOf<ActiveHazard>()
    private val props = mutableListOf<WorldProp>()
    private val groundDrops = mutableListOf<GroundDrop>()
    private val effects = mutableListOf<VisualEffect>()
    private val floatingTexts = mutableListOf<FloatingText>()
    private val exploredTiles = mutableSetOf<Int>()
    private val skillCooldowns = mutableMapOf<String, Double>()
    private val pendingCues = mutableListOf<SoundCue>()

    private var buffs = ActiveBuffState()
    private var townPortalReturnZoneId: String? = null
    private var townPortalReturnX: Double = 0.0
    private var townPortalReturnY: Double = 0.0
    private var townPortalOpenedInTown: Boolean = false
    private var cowPortalActiveInAct1: Boolean = false
    private var statusBanner: String? = null
    private var statusBannerTimer: Double = 0.0
    private var pendingTownService: TownServiceRequest? = null

    init {
        loadZone(hero.currentZoneId, preserveTownPortal = false)
    }

    fun updateHeroExternal(updatedHero: HeroSave) {
        val zoneChanged = updatedHero.currentZoneId != dungeon.zone.id || updatedHero.difficulty != hero.difficulty
        hero = updatedHero
        if (zoneChanged) {
            loadZone(updatedHero.currentZoneId, preserveTownPortal = true)
        } else {
            syncMercenaryMinion()
        }
    }

    fun stopMovement() {
        moveInputX = 0.0
        moveInputY = 0.0
        tapTargetX = null
        tapTargetY = null
    }

    fun setJoystickVector(dx: Double, dy: Double) {
        val cx = dx.coerceIn(-1.0, 1.0)
        val cy = dy.coerceIn(-1.0, 1.0)
        if (hypot(cx, cy) < 0.08) {
            moveInputX = 0.0
            moveInputY = 0.0
        } else {
            moveInputX = cx
            moveInputY = cy
            tapTargetX = null
            tapTargetY = null
        }
    }

    fun setTapDestination(worldX: Double, worldY: Double) {
        // Mobile ARPG precision: arena taps pick up loot, interact with nearby props/NPCs, or face/attack enemies
        // without setting a runaway auto-walk destination that moves the character on its own.
        val nearDrop = groundDrops.minByOrNull { hypot(it.x - worldX, it.y - worldY) }
        if (nearDrop != null && hypot(nearDrop.x - worldX, nearDrop.y - worldY) <= 1.6 &&
            hypot(nearDrop.x - playerX, nearDrop.y - playerY) <= 4.0
        ) {
            pickupGroundDrop(nearDrop.id)
            return
        }
        val nearProp = props.minByOrNull { hypot(it.x - worldX, it.y - worldY) }
        if (nearProp != null && hypot(nearProp.x - worldX, nearProp.y - worldY) <= 1.7 &&
            hypot(nearProp.x - playerX, nearProp.y - playerY) <= 4.2
        ) {
            interactWithProp(nearProp)
            return
        }
        val nearMonster = monsters.filter { it.alive }.minByOrNull { hypot(it.x - worldX, it.y - worldY) }
        if (nearMonster != null && hypot(nearMonster.x - worldX, nearMonster.y - worldY) <= 1.8) {
            facingAngle = atan2(nearMonster.y - playerY, nearMonster.x - playerX)
            if (hypot(nearMonster.x - playerX, nearMonster.y - playerY) <= 8.0) {
                castPrimaryAttack()
            }
        }
    }

    fun consumePendingTownService(): TownServiceRequest? {
        val req = pendingTownService
        pendingTownService = null
        return req
    }

    fun toggleRunWalk() {
        isRunning = !isRunning
        showBanner(if (isRunning) "Mode: Run" else "Mode: Walk (Defense preserved)")
    }

    fun openCowPortalInAct1Town() {
        cowPortalActiveInAct1 = true
        if (dungeon.zone.id == "act1_town" && props.none { it.kind == PropKind.COW_PORTAL }) {
            props.add(
                WorldProp(
                    id = "cow_portal",
                    kind = PropKind.COW_PORTAL,
                    x = playerX + 1.8,
                    y = playerY - 1.2,
                    targetZoneId = "secret_cow_level"
                )
            )
            emitCue(SoundCue.PORTAL_OPEN)
            showBanner("The Secret Cow Level Portal is open! Moo!")
        }
    }

    fun openTownPortal(): Boolean {
        if (!hero.alive) return false
        if (dungeon.zone.isTown) {
            if (townPortalReturnZoneId != null) {
                val dest = townPortalReturnZoneId!!
                val rx = townPortalReturnX
                val ry = townPortalReturnY
                loadZone(dest, preserveTownPortal = true)
                playerX = rx.coerceIn(2.0, dungeon.width - 2.0)
                playerY = ry.coerceIn(2.0, dungeon.height - 2.0)
                emitCue(SoundCue.PORTAL_OPEN)
                showBanner("Returned through Town Portal to ${dungeon.zone.name}")
                return true
            }
            showBanner("You are already in town.")
            return false
        }
        if (hero.tpScrolls <= 0) {
            showBanner("Out of Town Portal Scrolls! Buy more from Akara/Healer.")
            return false
        }
        hero = hero.copy(tpScrolls = hero.tpScrolls - 1)
        townPortalReturnZoneId = dungeon.zone.id
        townPortalReturnX = playerX
        townPortalReturnY = playerY
        townPortalOpenedInTown = true
        val town = WorldCatalog.townZoneForAct(dungeon.zone.act)
        loadZone(town.id, preserveTownPortal = true)
        emitCue(SoundCue.PORTAL_OPEN)
        showBanner("Town Portal opened to ${town.name}. Step into the blue portal to return!")
        return true
    }

    fun travelToZone(zoneId: String) {
        if (!WorldCatalog.zoneById.containsKey(zoneId)) return
        hero = hero.copy(currentZoneId = zoneId)
        loadZone(zoneId, preserveTownPortal = true)
    }

    fun interactNearest(): Boolean {
        // Priority 1: Pick up nearest ground drop
        val nearestDrop = groundDrops.minByOrNull { hypot(it.x - playerX, it.y - playerY) }
        if (nearestDrop != null && hypot(nearestDrop.x - playerX, nearestDrop.y - playerY) <= 2.4) {
            pickupGroundDrop(nearestDrop.id)
            return true
        }
        // Priority 2: Interact with nearest prop / NPC / portal
        val nearestProp = props.minByOrNull { hypot(it.x - playerX, it.y - playerY) }
        if (nearestProp != null && hypot(nearestProp.x - playerX, nearestProp.y - playerY) <= 2.6) {
            interactWithProp(nearestProp)
            return true
        }
        return false
    }

    fun useBeltSlot(slotIndex: Int): Boolean {
        if (!hero.alive || slotIndex !in hero.belt.indices) return false
        val potion = hero.belt[slotIndex] ?: return false
        val derived = StatCalculator.compute(hero, buffs.toHeroBuffs())
        val healScale = when (potion.qualityTier) {
            1 -> 0.35
            2 -> 0.55
            3 -> 0.78
            else -> 1.0
        }
        var newHp = hero.currentHp
        var newMana = hero.currentMana
        when (potion.category) {
            ItemCategory.POTION_HEALTH -> newHp = (newHp + derived.maxLife * healScale).coerceAtMost(derived.maxLife)
            ItemCategory.POTION_MANA -> newMana = (newMana + derived.maxMana * healScale).coerceAtMost(derived.maxMana)
            ItemCategory.POTION_REJUV -> {
                newHp = (newHp + derived.maxLife * 0.45).coerceAtMost(derived.maxLife)
                newMana = (newMana + derived.maxMana * 0.45).coerceAtMost(derived.maxMana)
            }
            ItemCategory.POTION_FULL_REJUV -> {
                newHp = derived.maxLife
                newMana = derived.maxMana
            }
            else -> return false
        }
        val updatedBelt = hero.belt.toMutableList()
        updatedBelt[slotIndex] = null
        // Auto-refill slot from inventory if player carries matching potion
        val invIdx = hero.inventory.indexOfFirst { it.category == potion.category }
        val updatedInv = hero.inventory.toMutableList()
        if (invIdx >= 0) {
            updatedBelt[slotIndex] = updatedInv.removeAt(invIdx)
        }
        hero = hero.copy(currentHp = newHp, currentMana = newMana, belt = updatedBelt, inventory = updatedInv)
        emitCue(SoundCue.POTION_DRINK)
        addFloatingText(playerX, playerY - 0.6, potion.name.substringBefore(" "), 0xFF4ADE80)
        return true
    }

    fun castPrimaryAttack() {
        if (!hero.alive || primaryCooldown > 0.0) return
        val derived = StatCalculator.compute(hero, buffs.toHeroBuffs())
        val weapon = hero.equipped[EquipSlot.MAIN_HAND]
        val attackSpeedMult = 1.0 / (1.0 + derived.ias / 100.0)
        primaryCooldown = (0.42 * attackSpeedMult).coerceAtLeast(0.16)
        swingTimer = 0.22

        val nearest = findNearestEnemy(8.0)
        if (nearest != null) {
            facingAngle = atan2(nearest.y - playerY, nearest.x - playerX)
        }

        val isRangedWeapon = weapon?.category == ItemCategory.WEAPON_BOW ||
            weapon?.category == ItemCategory.WEAPON_STAFF ||
            weapon?.category == ItemCategory.WEAPON_WAND

        if (isRangedWeapon) {
            val vx = cos(facingAngle) * 11.5
            val vy = sin(facingAngle) * 11.5
            projectiles.add(
                ActiveProjectile(
                    id = LootGenerator.newId(),
                    fromPlayer = true,
                    x = playerX + cos(facingAngle) * 0.4,
                    y = playerY + sin(facingAngle) * 0.4,
                    vx = vx,
                    vy = vy,
                    damageMin = derived.weaponMinDamage + derived.elementalMinBonus,
                    damageMax = derived.weaponMaxDamage + derived.elementalMaxBonus,
                    damageType = DamageType.PHYSICAL,
                    colorHex = 0xFFFDE68A
                )
            )
            emitCue(SoundCue.SPELL_CAST)
        } else {
            // Melee arc cleave
            effects.add(VisualEffect(LootGenerator.newId(), "slash", playerX, playerY, playerX + cos(facingAngle) * 2.0, playerY + sin(facingAngle) * 2.0, 2.0, 0xFFFDE68A, durationSec = 0.22))
            emitCue(SoundCue.MELEE_SWING)
            val targets = monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= 2.6 }
                .sortedBy { hypot(it.x - playerX, it.y - playerY) }
                .take(2)
            targets.forEach { target ->
                applyPlayerDamageToMonster(
                    monster = target,
                    minDmg = derived.weaponMinDamage + derived.elementalMinBonus,
                    maxDmg = derived.weaponMaxDamage + derived.elementalMaxBonus,
                    damageType = DamageType.PHYSICAL,
                    derived = derived,
                    checkHitChance = true,
                    allowLeech = true
                )
            }
        }
    }

    fun castSkill(skillId: String): Boolean {
        if (!hero.alive) return false
        val skill = SkillCatalog.get(skillId) ?: return false
        val derived = StatCalculator.compute(hero, buffs.toHeroBuffs())
        val effRank = StatCalculator.effectiveSkillRank(hero, skillId, derived.allSkillsBonus)
        if (effRank <= 0) {
            showBanner("Unlock ${skill.name} in Skill Trees first.")
            return false
        }
        if (skill.kind == SkillKind.PASSIVE) {
            showBanner("${skill.name} is an always-active passive skill.")
            return false
        }
        if (skill.kind == SkillKind.AURA) {
            hero = hero.copy(activeAuraId = if (hero.activeAuraId == skillId) null else skillId)
            showBanner(if (hero.activeAuraId == skillId) "Aura Active: ${skill.name}" else "Aura Deactivated")
            return true
        }

        val cd = skillCooldowns[skillId] ?: 0.0
        if (cd > 0.0) return false

        val manaCost = StatCalculator.skillManaCost(skill, effRank)
        if (hero.currentMana < manaCost) {
            showBanner("Not enough Mana for ${skill.name}!")
            return false
        }

        val speedDiv = if (skill.damageType == DamageType.PHYSICAL) {
            1.0 + derived.ias / 100.0
        } else {
            1.0 + derived.fcr / 100.0
        }
        skillCooldowns[skillId] = (skill.cooldownSec / speedDiv).coerceAtLeast(0.14)
        hero = hero.copy(currentMana = (hero.currentMana - manaCost).coerceAtLeast(0.0))
        swingTimer = 0.22

        val nearest = findNearestEnemy(skill.rangeTiles + 2.0)
        if (nearest != null) {
            facingAngle = atan2(nearest.y - playerY, nearest.x - playerX)
        }
        val (dmgMin, dmgMax) = StatCalculator.computeSkillDamageRange(hero, derived, skill)
        val colorHex = damageColorHex(skill.damageType)

        when (skill.kind) {
            SkillKind.MELEE_STRIKE, SkillKind.MELEE_CLEAVE -> {
                emitCue(SoundCue.MELEE_SWING)
                effects.add(VisualEffect(LootGenerator.newId(), "slash", playerX, playerY, playerX + cos(facingAngle) * skill.rangeTiles, playerY + sin(facingAngle) * skill.rangeTiles, skill.aoeRadiusTiles, colorHex, durationSec = 0.25))
                val maxTargets = if (skill.kind == SkillKind.MELEE_CLEAVE) 5 else 1
                val hitList = monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= skill.rangeTiles + 0.5 }
                    .sortedBy { hypot(it.x - playerX, it.y - playerY) }
                    .take(maxTargets)
                hitList.forEach { m ->
                    applyPlayerDamageToMonster(m, dmgMin, dmgMax, skill.damageType, derived, checkHitChance = skill.id != "pal_smite", allowLeech = true)
                    if (skill.id == "pal_smite" || skill.id == "bar_bash") {
                        m.stunTimer = maxOf(m.stunTimer, 0.7)
                    }
                }
            }
            SkillKind.WHIRLWIND -> {
                emitCue(SoundCue.MELEE_SWING)
                effects.add(VisualEffect(LootGenerator.newId(), "ring", playerX, playerY, radius = skill.aoeRadiusTiles, colorHex = 0xFFFCA5A5, durationSec = 0.35))
                // Dash slightly forward while slashing every monster around
                val nx = playerX + cos(facingAngle) * 1.4
                val ny = playerY + sin(facingAngle) * 1.4
                if (dungeon.isWalkable(nx, ny)) {
                    playerX = nx
                    playerY = ny
                }
                monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= skill.aoeRadiusTiles }.forEach { m ->
                    applyPlayerDamageToMonster(m, dmgMin, dmgMax, skill.damageType, derived, checkHitChance = true, allowLeech = true)
                }
            }
            SkillKind.PROJECTILE -> {
                emitCue(SoundCue.SPELL_CAST)
                projectiles.add(
                    ActiveProjectile(
                        id = LootGenerator.newId(),
                        fromPlayer = true,
                        x = playerX + cos(facingAngle) * 0.4,
                        y = playerY + sin(facingAngle) * 0.4,
                        vx = cos(facingAngle) * 12.0,
                        vy = sin(facingAngle) * 12.0,
                        damageMin = dmgMin,
                        damageMax = dmgMax,
                        damageType = skill.damageType,
                        colorHex = colorHex,
                        splashRadius = if (skill.id == "sor_fireball" || skill.id == "ama_freezing_arrow") skill.aoeRadiusTiles else 0.0,
                        piercing = skill.id == "nec_bone_spear"
                    )
                )
            }
            SkillKind.MULTI_PROJECTILE -> {
                emitCue(SoundCue.SPELL_CAST)
                val count = (3 + effRank / 3).coerceIn(3, 9)
                val spread = 0.75
                for (i in 0 until count) {
                    val frac = if (count == 1) 0.0 else (i.toDouble() / (count - 1)) - 0.5
                    val angle = facingAngle + frac * spread
                    projectiles.add(
                        ActiveProjectile(
                            id = LootGenerator.newId(),
                            fromPlayer = true,
                            x = playerX + cos(angle) * 0.4,
                            y = playerY + sin(angle) * 0.4,
                            vx = cos(angle) * 11.0,
                            vy = sin(angle) * 11.0,
                            damageMin = dmgMin,
                            damageMax = dmgMax,
                            damageType = skill.damageType,
                            colorHex = colorHex
                        )
                    )
                }
            }
            SkillKind.CHAIN_LIGHTNING -> {
                emitCue(SoundCue.SPELL_CAST)
                val chainTargets = monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= skill.rangeTiles }
                    .sortedBy { hypot(it.x - playerX, it.y - playerY) }
                    .take((4 + effRank / 3).coerceAtMost(8))
                var prevX = playerX
                var prevY = playerY
                chainTargets.forEach { m ->
                    effects.add(VisualEffect(LootGenerator.newId(), "lightning_arc", prevX, prevY, m.x, m.y, colorHex = 0xFFFDE047, durationSec = 0.3))
                    applyPlayerDamageToMonster(m, dmgMin, dmgMax, DamageType.LIGHTNING, derived, checkHitChance = false, allowLeech = false)
                    prevX = m.x
                    prevY = m.y
                }
            }
            SkillKind.NOVA -> {
                emitCue(SoundCue.SPELL_CAST)
                effects.add(VisualEffect(LootGenerator.newId(), "ring", playerX, playerY, radius = skill.aoeRadiusTiles, colorHex = colorHex, durationSec = 0.4))
                monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= skill.aoeRadiusTiles }.forEach { m ->
                    applyPlayerDamageToMonster(m, dmgMin, dmgMax, skill.damageType, derived, checkHitChance = false, allowLeech = false)
                    if (skill.damageType == DamageType.COLD) m.chillTimer = maxOf(m.chillTimer, 4.0)
                    if (skill.id == "bar_war_cry") m.stunTimer = maxOf(m.stunTimer, 1.5)
                }
            }
            SkillKind.METEOR_AOE -> {
                emitCue(SoundCue.SPELL_CAST)
                val tx = nearest?.x ?: (playerX + cos(facingAngle) * 4.0)
                val ty = nearest?.y ?: (playerY + sin(facingAngle) * 4.0)
                hazards.add(ActiveHazard(LootGenerator.newId(), "meteor_pending", tx, ty, skill.aoeRadiusTiles, dmgMin, dmgMax, DamageType.FIRE, remainingSec = 0.55))
                effects.add(VisualEffect(LootGenerator.newId(), "ring", tx, ty, radius = skill.aoeRadiusTiles, colorHex = 0xFFF97316, durationSec = 0.55))
            }
            SkillKind.BLIZZARD_AOE -> {
                emitCue(SoundCue.SPELL_CAST)
                val tx = nearest?.x ?: (playerX + cos(facingAngle) * 4.0)
                val ty = nearest?.y ?: (playerY + sin(facingAngle) * 4.0)
                hazards.add(ActiveHazard(LootGenerator.newId(), "blizzard", tx, ty, skill.aoeRadiusTiles, dmgMin * 0.45, dmgMax * 0.45, DamageType.COLD, remainingSec = 3.8, tickTimer = 0.05))
            }
            SkillKind.HAMMER_SPIRAL -> {
                emitCue(SoundCue.SPELL_CAST)
                projectiles.add(
                    ActiveProjectile(
                        id = LootGenerator.newId(),
                        fromPlayer = true,
                        x = playerX,
                        y = playerY,
                        vx = 0.0,
                        vy = 0.0,
                        damageMin = dmgMin,
                        damageMax = dmgMax,
                        damageType = DamageType.MAGIC,
                        colorHex = 0xFFFDE047,
                        radius = 0.65,
                        piercing = true,
                        spiralOriginX = playerX,
                        spiralOriginY = playerY,
                        isSpiralHammer = true,
                        maxLifeSec = 2.6
                    )
                )
            }
            SkillKind.TELEPORT -> {
                emitCue(SoundCue.PORTAL_OPEN)
                var dist = skill.rangeTiles
                var destX = playerX
                var destY = playerY
                while (dist >= 1.0) {
                    val cx = playerX + cos(facingAngle) * dist
                    val cy = playerY + sin(facingAngle) * dist
                    if (dungeon.isWalkable(cx, cy)) {
                        destX = cx
                        destY = cy
                        break
                    }
                    dist -= 0.5
                }
                effects.add(VisualEffect(LootGenerator.newId(), "ring", playerX, playerY, radius = 1.4, colorHex = 0xFF60A5FA, durationSec = 0.3))
                playerX = destX
                playerY = destY
                effects.add(VisualEffect(LootGenerator.newId(), "ring", playerX, playerY, radius = 1.4, colorHex = 0xFF93C5FD, durationSec = 0.3))
                revealFogAround(playerX, playerY)
            }
            SkillKind.CORPSE_EXPLOSION -> {
                val corpse = monsters.firstOrNull { !it.alive && it.corpseAvailable && hypot(it.x - playerX, it.y - playerY) <= skill.rangeTiles }
                if (corpse == null) {
                    showBanner("No nearby monster corpse to detonate!")
                    return false
                }
                corpse.corpseAvailable = false
                emitCue(SoundCue.MONSTER_DEATH)
                effects.add(VisualEffect(LootGenerator.newId(), "explosion", corpse.x, corpse.y, radius = skill.aoeRadiusTiles, colorHex = 0xFFDC2626, durationSec = 0.45))
                val blastMin = corpse.maxHp * 0.55 + dmgMin * 0.5
                val blastMax = corpse.maxHp * 0.85 + dmgMax * 0.5
                monsters.filter { it.alive && hypot(it.x - corpse.x, it.y - corpse.y) <= skill.aoeRadiusTiles }.forEach { m ->
                    applyPlayerDamageToMonster(m, blastMin, blastMax, DamageType.FIRE, derived, checkHitChance = false, allowLeech = false)
                }
            }
            SkillKind.SUMMON -> {
                emitCue(SoundCue.SPELL_CAST)
                val masteryRank = StatCalculator.effectiveSkillRank(hero, "nec_skeleton_mastery", derived.allSkillsBonus)
                val masteryMult = 1.0 + masteryRank * 0.22
                when (skill.id) {
                    "nec_raise_skeleton" -> {
                        val maxSkels = (3 + effRank / 3).coerceAtMost(8)
                        val currentSkels = minions.filter { it.kind == "skeleton" }
                        if (currentSkels.size >= maxSkels) {
                            minions.remove(currentSkels.first())
                        }
                        minions.add(
                            ActiveMinion(
                                id = LootGenerator.newId(),
                                name = "Skeleton",
                                kind = "skeleton",
                                x = playerX + rng.nextDouble(-1.0, 1.0),
                                y = playerY + rng.nextDouble(-1.0, 1.0),
                                hp = (75.0 + effRank * 22.0) * masteryMult,
                                maxHp = (75.0 + effRank * 22.0) * masteryMult,
                                damageMin = dmgMin * masteryMult,
                                damageMax = dmgMax * masteryMult,
                                colorHex = 0xFFE5E7EB
                            )
                        )
                    }
                    "nec_clay_golem" -> {
                        minions.removeAll { it.kind == "golem" }
                        val hp = (220.0 + effRank * 55.0) * masteryMult
                        minions.add(
                            ActiveMinion(
                                id = LootGenerator.newId(), name = "Clay Golem", kind = "golem",
                                x = playerX + 0.8, y = playerY + 0.8,
                                hp = hp, maxHp = hp,
                                damageMin = dmgMin * masteryMult, damageMax = dmgMax * masteryMult,
                                colorHex = 0xFFB45309
                            )
                        )
                    }
                    "ama_valkyrie" -> {
                        minions.removeAll { it.kind == "valkyrie" }
                        val hp = 320.0 + effRank * 65.0
                        minions.add(
                            ActiveMinion(
                                id = LootGenerator.newId(), name = "Valkyrie", kind = "valkyrie",
                                x = playerX + 0.8, y = playerY - 0.8,
                                hp = hp, maxHp = hp,
                                damageMin = dmgMin, damageMax = dmgMax,
                                colorHex = 0xFFFACC15
                            )
                        )
                    }
                }
                addFloatingText(playerX, playerY - 0.8, "Summoned ${skill.name}", 0xFF86EFAC)
            }
            SkillKind.CURSE -> {
                emitCue(SoundCue.SPELL_CAST)
                val cx = nearest?.x ?: (playerX + cos(facingAngle) * 3.5)
                val cy = nearest?.y ?: (playerY + sin(facingAngle) * 3.5)
                val curseType = when (skill.id) {
                    "nec_decrepify" -> CurseType.DECREPIFY
                    "nec_life_tap" -> CurseType.LIFE_TAP
                    else -> CurseType.AMPLIFY_DAMAGE
                }
                effects.add(VisualEffect(LootGenerator.newId(), "ring", cx, cy, radius = skill.aoeRadiusTiles, colorHex = 0xFFC084FC, durationSec = 0.45))
                monsters.filter { it.alive && hypot(it.x - cx, it.y - cy) <= skill.aoeRadiusTiles }.forEach { m ->
                    m.curse = curseType
                    m.curseTimer = 12.0 + effRank * 1.5
                }
                addFloatingText(cx, cy - 0.6, skill.name, 0xFFC084FC)
            }
            SkillKind.WARCRY -> {
                emitCue(SoundCue.SHRINE_ACTIVATE)
                effects.add(VisualEffect(LootGenerator.newId(), "ring", playerX, playerY, radius = skill.aoeRadiusTiles, colorHex = 0xFFF59E0B, durationSec = 0.45))
                if (skill.id == "bar_battle_orders") {
                    val mult = 1.35 + effRank * 0.04
                    buffs = buffs.copy(battleOrdersSec = 90.0, battleOrdersMult = mult)
                    val newDerived = StatCalculator.compute(hero, buffs.toHeroBuffs())
                    hero = hero.copy(
                        currentHp = (hero.currentHp * mult).coerceAtMost(newDerived.maxLife),
                        currentMana = (hero.currentMana * mult).coerceAtMost(newDerived.maxMana)
                    )
                    addFloatingText(playerX, playerY - 0.8, "Battle Orders!", 0xFFFBBF24)
                } else {
                    // Howl knockback + stun
                    monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= skill.aoeRadiusTiles }.forEach { m ->
                        val ang = atan2(m.y - playerY, m.x - playerX)
                        val kx = m.x + cos(ang) * 2.0
                        val ky = m.y + sin(ang) * 2.0
                        if (dungeon.isWalkable(kx, ky)) {
                            m.x = kx
                            m.y = ky
                        }
                        m.stunTimer = maxOf(m.stunTimer, 1.4)
                    }
                    addFloatingText(playerX, playerY - 0.8, "HOWL!", 0xFFF97316)
                }
            }
            SkillKind.AURA, SkillKind.PASSIVE -> Unit
        }
        return true
    }

    // Core 60 FPS fixed-step simulation tick
    fun tick(dtSec: Double): WorldSnapshot {
        val dt = dtSec.coerceIn(0.0, 0.1)
        worldTimeSec += dt
        val derived = StatCalculator.compute(hero, buffs.toHeroBuffs())

        if (statusBannerTimer > 0.0) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0.0) statusBanner = null
        }
        if (primaryCooldown > 0.0) primaryCooldown = (primaryCooldown - dt).coerceAtLeast(0.0)
        if (swingTimer > 0.0) swingTimer = (swingTimer - dt).coerceAtLeast(0.0)

        // Cooldowns & buffs
        skillCooldowns.keys.toList().forEach { key ->
            val rem = (skillCooldowns[key] ?: 0.0) - dt
            if (rem <= 0.0) skillCooldowns.remove(key) else skillCooldowns[key] = rem
        }
        if (buffs.battleOrdersSec > 0.0) {
            buffs = buffs.copy(battleOrdersSec = (buffs.battleOrdersSec - dt).coerceAtLeast(0.0))
        }
        if (buffs.shrineSec > 0.0) {
            val rem = (buffs.shrineSec - dt).coerceAtLeast(0.0)
            buffs = if (rem <= 0.0) {
                buffs.copy(shrineName = null, shrineSec = 0.0, shrineCombatAr = 0, shrineArmorPct = 0, shrineResist = 0, shrineXpMult = 1.0, shrineSkillBonus = 0, shrineManaMult = 1.0)
            } else {
                buffs.copy(shrineSec = rem)
            }
        }

        if (hero.alive) {
            playTimeAccumulator += dt
            if (playTimeAccumulator >= 1.0) {
                val whole = playTimeAccumulator.toLong()
                playTimeAccumulator -= whole
                hero = hero.copy(playTimeSec = hero.playTimeSec + whole)
            }
            val startEpoch = zoneEpoch
            updatePlayerMovement(dt, derived)
            updateRegen(dt, derived)
            if (zoneEpoch == startEpoch) updateMinions(dt, derived)
            if (zoneEpoch == startEpoch) updateMonsters(dt, derived, startEpoch)
            if (zoneEpoch == startEpoch) updateProjectiles(dt, derived, startEpoch)
            if (zoneEpoch == startEpoch) updateHazards(dt, derived, startEpoch)
            if (zoneEpoch == startEpoch) autoPickupNearbyGold()
        }

        // Advance visual effects & floating damage numbers
        effects.forEach { it.ageSec += dt }
        effects.removeAll { it.ageSec >= it.durationSec }
        floatingTexts.forEach { it.ageSec += dt }
        floatingTexts.removeAll { it.ageSec >= it.durationSec }

        val emittedCues = pendingCues.toList()
        pendingCues.clear()

        return WorldSnapshot(
            hero = hero,
            derived = derived,
            dungeon = dungeon,
            playerX = playerX,
            playerY = playerY,
            facingAngle = facingAngle,
            isRunning = isRunning,
            swingAnimProgress = (swingTimer / 0.22).coerceIn(0.0, 1.0),
            walkAnimPhase = walkAnimPhase,
            worldTimeSec = worldTimeSec,
            monsters = monsters.map { it.copy() },
            minions = minions.map { it.copy() },
            projectiles = projectiles.map { it.copy(hitMonsterIds = it.hitMonsterIds.toMutableSet()) },
            hazards = hazards.map { it.copy() },
            props = props.toList(),
            groundDrops = groundDrops.toList(),
            effects = effects.map { it.copy() },
            floatingTexts = floatingTexts.map { it.copy() },
            exploredTiles = exploredTiles.toSet(),
            skillCooldowns = skillCooldowns.toMap(),
            buffs = buffs,
            activeTownPortalReturnZoneId = townPortalReturnZoneId,
            statusBanner = statusBanner,
            pendingTownService = pendingTownService,
            soundCues = emittedCues
        )
    }

    private fun updatePlayerMovement(dt: Double, derived: DerivedHeroStats) {
        var vx = moveInputX
        var vy = moveInputY
        if (hypot(vx, vy) < 0.08 && tapTargetX != null && tapTargetY != null) {
            val dx = tapTargetX!! - playerX
            val dy = tapTargetY!! - playerY
            val dist = hypot(dx, dy)
            if (dist < 0.25) {
                tapTargetX = null
                tapTargetY = null
            } else {
                vx = dx / dist
                vy = dy / dist
            }
        }
        val mag = hypot(vx, vy)
        if (mag > 0.08) {
            val nx = vx / mag
            val ny = vy / mag
            facingAngle = atan2(ny, nx)
            val actuallyRunning = isRunning && hero.currentStamina > 2.0
            val speed = if (actuallyRunning) derived.moveSpeedTilesPerSec else derived.moveSpeedTilesPerSec * 0.62
            val stepX = playerX + nx * speed * dt
            val stepY = playerY + ny * speed * dt
            if (dungeon.isWalkable(stepX, playerY)) playerX = stepX
            if (dungeon.isWalkable(playerX, stepY)) playerY = stepY
            walkAnimPhase += dt * (if (actuallyRunning) 11.5 else 7.2)

            if (actuallyRunning && !dungeon.zone.isTown) {
                hero = hero.copy(currentStamina = (hero.currentStamina - 6.5 * dt).coerceAtLeast(0.0))
            }
            revealFogAround(playerX, playerY)
        } else {
            val regenRate = if (dungeon.zone.isTown) 35.0 else 16.0
            hero = hero.copy(currentStamina = (hero.currentStamina + regenRate * dt).coerceAtMost(derived.maxStamina))
        }
    }

    private fun updateRegen(dt: Double, derived: DerivedHeroStats) {
        val hpRate = if (dungeon.zone.isTown) derived.maxLife * 0.25 else derived.lifeRegenPerSec
        val mpRate = if (dungeon.zone.isTown) derived.maxMana * 0.25 else derived.manaRegenPerSec
        hero = hero.copy(
            currentHp = (hero.currentHp + hpRate * dt).coerceAtMost(derived.maxLife),
            currentMana = (hero.currentMana + mpRate * dt).coerceAtMost(derived.maxMana)
        )
    }

    private fun updateMinions(dt: Double, derived: DerivedHeroStats) {
        val deadMinions = mutableListOf<ActiveMinion>()
        minions.toList().forEach { minion ->
            if (minion.hp <= 0.0) {
                deadMinions.add(minion)
                return@forEach
            }
            if (minion.attackCooldown > 0.0) minion.attackCooldown -= dt
            val target = monsters.filter { it.alive }.minByOrNull { hypot(it.x - minion.x, it.y - minion.y) }
            if (target != null && hypot(target.x - playerX, target.y - playerY) < 10.0) {
                val dist = hypot(target.x - minion.x, target.y - minion.y)
                val desiredRange = if (minion.isRanged) 5.0 else 1.5
                if (dist > desiredRange) {
                    val ang = atan2(target.y - minion.y, target.x - minion.x)
                    val nx = minion.x + cos(ang) * 4.2 * dt
                    val ny = minion.y + sin(ang) * 4.2 * dt
                    if (dungeon.isWalkable(nx, ny)) {
                        minion.x = nx
                        minion.y = ny
                    }
                } else if (minion.attackCooldown <= 0.0) {
                    minion.attackCooldown = 0.85
                    applyPlayerDamageToMonster(target, minion.damageMin, minion.damageMax, DamageType.PHYSICAL, derived, checkHitChance = false, allowLeech = false)
                    if (minion.kind == "golem" || (minion.kind == "mercenary" && hero.mercenary.type.actOrigin == 2)) {
                        target.chillTimer = maxOf(target.chillTimer, 2.5)
                    }
                }
            } else {
                // Follow hero cleanly
                val distHero = hypot(playerX - minion.x, playerY - minion.y)
                if (distHero > 2.2) {
                    val ang = atan2(playerY - minion.y, playerX - minion.x)
                    val nx = minion.x + cos(ang) * 4.8 * dt
                    val ny = minion.y + sin(ang) * 4.8 * dt
                    if (dungeon.isWalkable(nx, ny)) {
                        minion.x = nx
                        minion.y = ny
                    }
                }
            }
        }
        deadMinions.forEach { m ->
            if (m.kind == "mercenary") {
                hero = hero.copy(mercenary = hero.mercenary.copy(alive = false, currentHp = 0))
                showBanner("${m.name} has fallen! Revive at Mercenary Captain in town.")
            }
            minions.remove(m)
        }
    }

    private fun updateMonsters(dt: Double, derived: DerivedHeroStats, startEpoch: Int) {
        for (m in monsters.toList()) {
            if (zoneEpoch != startEpoch || !hero.alive) break
            if (!m.alive) continue
            if (m.attackCooldown > 0.0) m.attackCooldown -= dt
            if (m.bossSpecialCooldown > 0.0) m.bossSpecialCooldown -= dt
            if (m.chillTimer > 0.0) m.chillTimer = (m.chillTimer - dt).coerceAtLeast(0.0)
            if (m.stunTimer > 0.0) m.stunTimer = (m.stunTimer - dt).coerceAtLeast(0.0)
            if (m.curseTimer > 0.0) {
                m.curseTimer = (m.curseTimer - dt).coerceAtLeast(0.0)
                if (m.curseTimer <= 0.0) m.curse = null
            }
            if (m.poisonTimer > 0.0) {
                m.poisonTimer = (m.poisonTimer - dt).coerceAtLeast(0.0)
                m.hp -= m.poisonDps * dt
                if (m.hp <= 0.0) {
                    handleMonsterDeath(m, derived)
                    continue
                }
            }
            if (m.stunTimer > 0.0) continue

            val distToPlayer = hypot(playerX - m.x, playerY - m.y)
            if (distToPlayer > 11.5) continue

            // Boss signature spells
            if (m.archetype.isBoss && m.bossSpecialCooldown <= 0.0 && distToPlayer < 8.5) {
                m.bossSpecialCooldown = 4.6
                triggerBossSignatureSpell(m)
            }

            val speedMult = (if (m.modifiers.contains(EliteModifier.EXTRA_FAST)) 1.38 else 1.0) *
                (if (m.chillTimer > 0.0) 0.55 else 1.0) *
                (if (m.curse == CurseType.DECREPIFY) 0.55 else 1.0)

            // Choose nearest target among hero or minions
            val nearMinion = minions.minByOrNull { hypot(it.x - m.x, it.y - m.y) }
            val minionDist = nearMinion?.let { hypot(it.x - m.x, it.y - m.y) } ?: Double.MAX_VALUE
            val targetMinion = nearMinion != null && minionDist < distToPlayer * 0.85
            val tx = if (targetMinion) nearMinion!!.x else playerX
            val ty = if (targetMinion) nearMinion!!.y else playerY
            val dist = hypot(tx - m.x, ty - m.y)

            if (dist > m.archetype.attackRange) {
                val ang = atan2(ty - m.y, tx - m.x)
                val nx = m.x + cos(ang) * m.archetype.moveSpeed * speedMult * dt
                val ny = m.y + sin(ang) * m.archetype.moveSpeed * speedMult * dt
                if (dungeon.isWalkable(nx, m.y)) m.x = nx
                if (dungeon.isWalkable(m.x, ny)) m.y = ny
            } else if (m.attackCooldown <= 0.0) {
                m.attackCooldown = m.archetype.attackCooldown / (if (m.modifiers.contains(EliteModifier.EXTRA_FAST)) 1.25 else 1.0)
                val rawDmg = rng.nextDouble(m.damageMin, m.damageMax.coerceAtLeast(m.damageMin + 1.0)) *
                    (if (m.curse == CurseType.DECREPIFY) 0.6 else 1.0)
                if (m.archetype.isRanged) {
                    val ang = atan2(ty - m.y, tx - m.x)
                    projectiles.add(
                        ActiveProjectile(
                            id = LootGenerator.newId(),
                            fromPlayer = false,
                            x = m.x,
                            y = m.y,
                            vx = cos(ang) * 7.8,
                            vy = sin(ang) * 7.8,
                            damageMin = rawDmg * 0.9,
                            damageMax = rawDmg * 1.1,
                            damageType = m.archetype.damageType,
                            colorHex = damageColorHex(m.archetype.damageType)
                        )
                    )
                } else if (targetMinion) {
                    nearMinion!!.hp -= rawDmg
                } else {
                    applyMonsterDamageToHero(m, rawDmg, m.archetype.damageType, derived)
                    if (zoneEpoch != startEpoch) break
                }
            }
        }
    }

    private fun triggerBossSignatureSpell(boss: ActiveMonster) {
        val ang = atan2(playerY - boss.y, playerX - boss.x)
        when (boss.archetype.id) {
            "andariel" -> {
                // Poison Nova ring of 8 bolts
                repeat(8) { i ->
                    val a = i * (PI / 4.0)
                    projectiles.add(ActiveProjectile(LootGenerator.newId(), false, boss.x, boss.y, cos(a) * 6.5, sin(a) * 6.5, boss.damageMin * 0.9, boss.damageMax, DamageType.POISON, 0xFF4ADE80))
                }
                addFloatingText(boss.x, boss.y - 1.0, "Poison Nova!", 0xFF4ADE80)
            }
            "diablo" -> {
                // Diablo Red Lightning Hose + Ring of Fire
                repeat(10) { i ->
                    val a = i * (2.0 * PI / 10.0)
                    projectiles.add(ActiveProjectile(LootGenerator.newId(), false, boss.x, boss.y, cos(a) * 7.2, sin(a) * 7.2, boss.damageMin, boss.damageMax * 1.2, DamageType.FIRE, 0xFFEF4444))
                }
                effects.add(VisualEffect(LootGenerator.newId(), "lightning_arc", boss.x, boss.y, playerX, playerY, colorHex = 0xFFEF4444, durationSec = 0.4))
                addFloatingText(boss.x, boss.y - 1.2, "NOT EVEN DEATH CAN SAVE YOU!", 0xFFEF4444)
            }
            else -> {
                // 3-bolt frost/magic barrage for Duriel / Mephisto / Baal / Cow King
                for (offset in listOf(-0.28, 0.0, 0.28)) {
                    val a = ang + offset
                    projectiles.add(ActiveProjectile(LootGenerator.newId(), false, boss.x, boss.y, cos(a) * 8.0, sin(a) * 8.0, boss.damageMin, boss.damageMax * 1.1, boss.archetype.damageType, damageColorHex(boss.archetype.damageType)))
                }
            }
        }
    }

    private fun updateProjectiles(dt: Double, derived: DerivedHeroStats, startEpoch: Int) {
        val toRemove = mutableListOf<ActiveProjectile>()
        for (p in projectiles.toList()) {
            if (zoneEpoch != startEpoch || !hero.alive) return
            p.ageSec += dt
            if (p.ageSec >= p.maxLifeSec) {
                toRemove.add(p)
                continue
            }
            if (p.isSpiralHammer) {
                val theta = p.ageSec * 7.5
                val r = 0.7 + p.ageSec * 1.85
                p.x = p.spiralOriginX + cos(theta) * r
                p.y = p.spiralOriginY + sin(theta) * r
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (!dungeon.isWalkable(p.x, p.y)) {
                    if (p.splashRadius > 0.0 && p.fromPlayer) {
                        triggerProjectileSplash(p, derived)
                    }
                    toRemove.add(p)
                    continue
                }
            }

            if (p.fromPlayer) {
                val hit = monsters.firstOrNull { m ->
                    m.alive && m.id !in p.hitMonsterIds && hypot(m.x - p.x, m.y - p.y) <= (p.radius + 0.45 * m.archetype.scale)
                }
                if (hit != null) {
                    p.hitMonsterIds.add(hit.id)
                    if (p.splashRadius > 0.0) {
                        triggerProjectileSplash(p, derived)
                    } else {
                        applyPlayerDamageToMonster(hit, p.damageMin, p.damageMax, p.damageType, derived, checkHitChance = p.damageType == DamageType.PHYSICAL, allowLeech = p.damageType == DamageType.PHYSICAL)
                        if (p.damageType == DamageType.COLD) hit.chillTimer = maxOf(hit.chillTimer, 3.0)
                    }
                    if (!p.piercing) toRemove.add(p)
                }
            } else {
                if (hypot(playerX - p.x, playerY - p.y) <= 0.75) {
                    val dmg = rng.nextDouble(p.damageMin, p.damageMax.coerceAtLeast(p.damageMin + 1.0))
                    applyMonsterDamageToHero(null, dmg, p.damageType, derived)
                    toRemove.add(p)
                    if (zoneEpoch != startEpoch) return
                }
            }
        }
        projectiles.removeAll(toRemove)
    }

    private fun triggerProjectileSplash(p: ActiveProjectile, derived: DerivedHeroStats) {
        effects.add(VisualEffect(LootGenerator.newId(), "explosion", p.x, p.y, radius = p.splashRadius, colorHex = p.colorHex, durationSec = 0.35))
        monsters.filter { it.alive && hypot(it.x - p.x, it.y - p.y) <= p.splashRadius }.forEach { m ->
            applyPlayerDamageToMonster(m, p.damageMin, p.damageMax, p.damageType, derived, checkHitChance = false, allowLeech = false)
            if (p.damageType == DamageType.COLD) m.chillTimer = maxOf(m.chillTimer, 3.5)
        }
    }

    private fun updateHazards(dt: Double, derived: DerivedHeroStats, startEpoch: Int) {
        val toAdd = mutableListOf<ActiveHazard>()
        val toRemove = mutableListOf<ActiveHazard>()
        for (h in hazards.toList()) {
            if (zoneEpoch != startEpoch) return
            h.remainingSec -= dt
            when (h.kind) {
                "meteor_pending" -> {
                    if (h.remainingSec <= 0.0) {
                        emitCue(SoundCue.MONSTER_DEATH)
                        effects.add(VisualEffect(LootGenerator.newId(), "explosion", h.x, h.y, radius = h.radius, colorHex = 0xFFF97316, durationSec = 0.5))
                        monsters.filter { it.alive && hypot(it.x - h.x, it.y - h.y) <= h.radius }.forEach { m ->
                            applyPlayerDamageToMonster(m, h.damageMin, h.damageMax, DamageType.FIRE, derived, checkHitChance = false, allowLeech = false)
                        }
                        toAdd.add(ActiveHazard(LootGenerator.newId(), "fire_patch", h.x, h.y, h.radius * 0.85, h.damageMin * 0.18, h.damageMax * 0.18, DamageType.FIRE, remainingSec = 3.2, tickTimer = 0.3))
                        toRemove.add(h)
                    }
                }
                "fire_patch", "blizzard" -> {
                    h.tickTimer -= dt
                    if (h.tickTimer <= 0.0) {
                        h.tickTimer = if (h.kind == "blizzard") 0.45 else 0.6
                        monsters.filter { it.alive && hypot(it.x - h.x, it.y - h.y) <= h.radius }.forEach { m ->
                            applyPlayerDamageToMonster(m, h.damageMin, h.damageMax, h.damageType, derived, checkHitChance = false, allowLeech = false)
                            if (h.kind == "blizzard") m.chillTimer = maxOf(m.chillTimer, 3.0)
                        }
                    }
                    if (h.remainingSec <= 0.0) toRemove.add(h)
                }
            }
        }
        hazards.removeAll(toRemove)
        hazards.addAll(toAdd)
    }

    private fun applyPlayerDamageToMonster(
        monster: ActiveMonster,
        minDmg: Double,
        maxDmg: Double,
        damageType: DamageType,
        derived: DerivedHeroStats,
        checkHitChance: Boolean,
        allowLeech: Boolean
    ) {
        if (!monster.alive) return
        if (checkHitChance) {
            val hitChance = StatCalculator.chanceToHitPct(hero.level, derived.attackRating, monster.level, monster.defense)
            if (rng.nextInt(100) >= hitChance) {
                addFloatingText(monster.x, monster.y - 0.7, "Miss", 0xFF94A3B8)
                return
            }
        }

        var dmg = rng.nextDouble(minDmg, maxDmg.coerceAtLeast(minDmg + 1.0))
        var isCrit = false
        if (damageType == DamageType.PHYSICAL && rng.nextInt(100) < derived.deadlyStrikePct) {
            dmg *= 2.0
            isCrit = true
        }
        if (damageType == DamageType.PHYSICAL && rng.nextInt(100) < derived.crushingBlowPct) {
            val cbBonus = monster.hp * (if (monster.archetype.isBoss) 0.10 else 0.22)
            dmg += cbBonus
            addFloatingText(monster.x, monster.y - 1.1, "Crushing Blow!", 0xFFFACC15)
        }

        // Monster elemental & physical resistance + Conviction Aura shred + Amplify Damage
        val convRank = if (hero.activeAuraId == "pal_conviction") {
            StatCalculator.effectiveSkillRank(hero, "pal_conviction", derived.allSkillsBonus)
        } else 0
        val convShred = if (convRank > 0) 35 + convRank * 3 else 0

        var resist = when (damageType) {
            DamageType.FIRE -> monster.archetype.fireRes + (if (monster.modifiers.contains(EliteModifier.FIRE_ENCHANTED)) 40 else 0) - convShred
            DamageType.COLD -> monster.archetype.coldRes + (if (monster.modifiers.contains(EliteModifier.COLD_ENCHANTED)) 40 else 0) - convShred
            DamageType.LIGHTNING -> monster.archetype.lightRes + (if (monster.modifiers.contains(EliteModifier.LIGHTNING_ENCHANTED)) 40 else 0) - convShred
            DamageType.POISON -> monster.archetype.poisonRes
            DamageType.PHYSICAL -> (if (monster.modifiers.contains(EliteModifier.STONE_SKIN)) 35 else 0) -
                (if (monster.curse == CurseType.AMPLIFY_DAMAGE) 75 else 0)
            DamageType.MAGIC -> 0
        }
        if (hero.difficulty == Difficulty.HELL && damageType != DamageType.MAGIC && damageType != DamageType.PHYSICAL) {
            resist += 25
        }
        resist = resist.coerceIn(-100, 90)
        dmg *= (1.0 - resist / 100.0)

        val finalDmg = dmg.coerceAtLeast(1.0)
        monster.hp -= finalDmg
        emitCue(SoundCue.MONSTER_HIT)

        if (damageType == DamageType.POISON) {
            monster.poisonTimer = 4.0
            monster.poisonDps = finalDmg * 0.45
        }

        // Life & Mana Leech (+ Necromancer Life Tap curse!)
        if (allowLeech) {
            val extraTap = if (monster.curse == CurseType.LIFE_TAP) 35 else 0
            val totalLifeLeech = derived.lifeLeechPct + extraTap
            if (totalLifeLeech > 0 || derived.manaLeechPct > 0) {
                val gainedHp = finalDmg * (totalLifeLeech / 100.0)
                val gainedMp = finalDmg * (derived.manaLeechPct / 100.0)
                hero = hero.copy(
                    currentHp = (hero.currentHp + gainedHp).coerceAtMost(derived.maxLife),
                    currentMana = (hero.currentMana + gainedMp).coerceAtMost(derived.maxMana)
                )
            }
        }

        val dmgText = if (isCrit) "${finalDmg.roundToInt()}!" else "${finalDmg.roundToInt()}"
        addFloatingText(monster.x, monster.y - 0.65, dmgText, if (isCrit) 0xFFFACC15 else damageColorHex(damageType))

        if (monster.hp <= 0.0) {
            handleMonsterDeath(monster, derived)
        }
    }

    private fun applyMonsterDamageToHero(
        attacker: ActiveMonster?,
        rawDamage: Double,
        damageType: DamageType,
        derived: DerivedHeroStats
    ) {
        if (!hero.alive || dungeon.zone.isTown) return

        // Dodge passive
        if (rng.nextInt(100) < derived.dodgeChancePct) {
            addFloatingText(playerX, playerY - 0.8, "Dodged", 0xFF93C5FD)
            return
        }
        // Shield Block
        if (damageType == DamageType.PHYSICAL && rng.nextInt(100) < derived.blockChancePct) {
            addFloatingText(playerX, playerY - 0.8, "Blocked", 0xFFFDE68A)
            return
        }
        // Defense check for physical hits (reduced while running — authentic D2 rule!)
        if (attacker != null && damageType == DamageType.PHYSICAL) {
            val effDef = if (isRunning) derived.defense / 3 else derived.defense
            val monsterAr = attacker.level * 22 + 35
            val monsterHitPct = StatCalculator.chanceToHitPct(attacker.level, monsterAr, hero.level, effDef)
            if (rng.nextInt(100) >= monsterHitPct) {
                addFloatingText(playerX, playerY - 0.8, "Evaded", 0xFF94A3B8)
                return
            }
        }

        val resist = when (damageType) {
            DamageType.FIRE -> derived.fireRes
            DamageType.COLD -> derived.coldRes
            DamageType.LIGHTNING -> derived.lightningRes
            DamageType.POISON -> derived.poisonRes
            DamageType.PHYSICAL -> derived.damageReducePct
            DamageType.MAGIC -> 0
        }
        val finalDmg = (rawDamage * (1.0 - resist / 100.0)).coerceAtLeast(1.0)
        var newMana = hero.currentMana
        if (attacker != null && attacker.modifiers.contains(EliteModifier.MANA_BURN)) {
            newMana = (newMana - finalDmg * 0.7).coerceAtLeast(0.0)
        }

        val newHp = hero.currentHp - finalDmg
        addFloatingText(playerX, playerY - 0.8, "-${finalDmg.roundToInt()}", 0xFFEF4444)

        if (newHp <= 0.0) {
            handleHeroDeath(derived)
        } else {
            hero = hero.copy(currentHp = newHp, currentMana = newMana)
        }
    }

    private fun handleHeroDeath(derived: DerivedHeroStats) {
        emitCue(SoundCue.HERO_DEATH)
        if (hero.hardcore) {
            hero = hero.copy(alive = false, currentHp = 0.0)
            showBanner("YOUR DEEDS OF VALOR WILL BE REMEMBERED. (Hardcore Death)")
        } else {
            val goldLoss = (hero.gold * 0.10).toInt()
            val xpLoss = when (hero.difficulty) {
                Difficulty.NORMAL -> 0L
                Difficulty.NIGHTMARE -> (StatCalculator.xpToNextLevel(hero.level) * 0.05).toLong()
                Difficulty.HELL -> (StatCalculator.xpToNextLevel(hero.level) * 0.10).toLong()
            }
            val minXpForLvl = StatCalculator.xpRequiredForLevel(hero.level)
            val town = WorldCatalog.townZoneForAct(dungeon.zone.act)
            hero = hero.copy(
                gold = (hero.gold - goldLoss).coerceAtLeast(0),
                xp = (hero.xp - xpLoss).coerceAtLeast(minXpForLvl),
                currentHp = derived.maxLife,
                currentMana = derived.maxMana,
                currentStamina = derived.maxStamina,
                currentZoneId = town.id
            )
            loadZone(town.id, preserveTownPortal = true)
            showBanner("You have died! Returned to ${town.name} (-$goldLoss Gold).")
        }
    }

    private fun handleMonsterDeath(monster: ActiveMonster, derived: DerivedHeroStats) {
        monster.alive = false
        monster.hp = 0.0
        monster.corpseAvailable = !monster.archetype.isBoss
        emitCue(SoundCue.MONSTER_DEATH)

        // XP & Level Ups
        val xpGain = (monster.xpReward * buffs.toHeroBuffs().shrineXpMultiplier).toLong().coerceAtLeast(5L)
        val (leveledHero, levelsGained) = StatCalculator.applyXpAndLevelUps(hero, xpGain)
        hero = leveledHero.copy(
            killsTotal = leveledHero.killsTotal + 1,
            bossesKilled = if (monster.archetype.isBoss) leveledHero.bossesKilled + monster.archetype.id else leveledHero.bossesKilled
        )
        if (levelsGained > 0) {
            emitCue(SoundCue.LEVEL_UP)
            effects.add(VisualEffect(LootGenerator.newId(), "level_up", playerX, playerY, radius = 3.2, colorHex = 0xFFFACC15, durationSec = 0.85))
            addFloatingText(playerX, playerY - 1.2, "LEVEL UP! (Lv ${hero.level})", 0xFFFACC15)
            showBanner("Level ${hero.level} reached! +${levelsGained * 5} Stat Points & +$levelsGained Skill Point!")
        }

        // Gold & Loot Drops
        val goldAmount = ((rng.nextInt(12, 34) + monster.level * 5) *
            (if (monster.archetype.isBoss) 6.0 else if (monster.isUniqueElite) 2.5 else 1.0) *
            (1.0 + derived.goldFindPct / 100.0)).toInt()
        groundDrops.add(GroundDrop(LootGenerator.newId(), monster.x + rng.nextDouble(-0.5, 0.5), monster.y + rng.nextDouble(-0.5, 0.5), goldAmount = goldAmount))

        val items = LootGenerator.rollMonsterLoot(
            monsterLevel = monster.level,
            difficulty = hero.difficulty,
            magicFindPct = derived.magicFindPct,
            isElite = monster.isChampion || monster.isUniqueElite,
            isBoss = monster.archetype.isBoss,
            rng = rng
        )
        items.forEachIndexed { idx, item ->
            val ang = idx * 1.4
            groundDrops.add(
                GroundDrop(
                    id = LootGenerator.newId(),
                    x = monster.x + cos(ang) * 0.65,
                    y = monster.y + sin(ang) * 0.65,
                    item = item
                )
            )
            if (item.rarity == com.denberg28.buildmaker.model.ItemRarity.UNIQUE ||
                item.rarity == com.denberg28.buildmaker.model.ItemRarity.SET ||
                item.rarity == com.denberg28.buildmaker.model.ItemRarity.RUNE
            ) {
                emitCue(SoundCue.RUNE_OR_UNIQUE_DROP)
            } else {
                emitCue(SoundCue.LOOT_DROP)
            }
        }

        // Quest progress & Act / Difficulty unlocks
        updateQuestProgressOnKill(monster)
    }

    private fun updateQuestProgressOnKill(monster: ActiveMonster) {
        val zoneId = dungeon.zone.id
        val updatedQuests = hero.quests.toMutableMap()
        var newlyCompletedTitle: String? = null
        var unlockedWaypoint: String? = null
        var nextDiff: Difficulty = hero.highestUnlockedDifficulty

        WorldCatalog.quests.forEach { qDef ->
            if (qDef.zoneId != zoneId) return@forEach
            val existing = updatedQuests[qDef.id] ?: QuestProgress(qDef.id, QuestStatus.ACTIVE, 0, qDef.targetCount)
            if (existing.status == QuestStatus.COMPLETED || existing.status == QuestStatus.REWARD_CLAIMED) return@forEach

            val matches = qDef.targetMonsterId == null || qDef.targetMonsterId == monster.archetype.id
            if (matches) {
                val nextCount = (existing.currentCount + 1).coerceAtMost(qDef.targetCount)
                val finished = nextCount >= qDef.targetCount
                updatedQuests[qDef.id] = existing.copy(
                    status = if (finished) QuestStatus.COMPLETED else QuestStatus.ACTIVE,
                    currentCount = nextCount
                )
                if (finished) {
                    newlyCompletedTitle = qDef.title
                    when (qDef.id) {
                        "q_andariel" -> unlockedWaypoint = "act2_town"
                        "q_duriel" -> unlockedWaypoint = "act3_town"
                        "q_mephisto" -> unlockedWaypoint = "act4_town"
                        "q_diablo" -> unlockedWaypoint = "act5_town"
                        "q_baal" -> {
                            nextDiff = when (hero.difficulty) {
                                Difficulty.NORMAL -> Difficulty.NIGHTMARE
                                Difficulty.NIGHTMARE -> Difficulty.HELL
                                Difficulty.HELL -> Difficulty.HELL
                            }
                        }
                    }
                }
            }
        }

        val wps = if (unlockedWaypoint != null) hero.unlockedWaypoints + unlockedWaypoint!! else hero.unlockedWaypoints
        hero = hero.copy(
            quests = updatedQuests,
            unlockedWaypoints = wps,
            highestUnlockedDifficulty = if (nextDiff.ordinal > hero.highestUnlockedDifficulty.ordinal) nextDiff else hero.highestUnlockedDifficulty
        )
        if (newlyCompletedTitle != null) {
            showBanner("Quest Completed: $newlyCompletedTitle! Open Quest Log (Q) to claim your reward.")
        }
    }

    private fun autoPickupNearbyGold() {
        val goldDrops = groundDrops.filter { it.item == null && it.goldAmount > 0 && hypot(it.x - playerX, it.y - playerY) <= 1.6 }
        if (goldDrops.isEmpty()) return
        val sum = goldDrops.sumOf { it.goldAmount }
        groundDrops.removeAll(goldDrops)
        hero = hero.copy(gold = hero.gold + sum)
        emitCue(SoundCue.GOLD_PICKUP)
        addFloatingText(playerX, playerY - 0.6, "+$sum Gold", 0xFFFACC15)
    }

    fun pickupGroundDrop(dropId: String): Boolean {
        val drop = groundDrops.firstOrNull { it.id == dropId } ?: return false
        if (drop.item == null) {
            groundDrops.remove(drop)
            hero = hero.copy(gold = hero.gold + drop.goldAmount)
            emitCue(SoundCue.GOLD_PICKUP)
            addFloatingText(drop.x, drop.y - 0.5, "+${drop.goldAmount} Gold", 0xFFFACC15)
            return true
        }

        val item = drop.item
        // Scrolls stack cleanly onto counters
        if (item.category == ItemCategory.SCROLL_TP) {
            groundDrops.remove(drop)
            hero = hero.copy(tpScrolls = (hero.tpScrolls + 1).coerceAtMost(40))
            addFloatingText(drop.x, drop.y - 0.5, "+1 TP Scroll", 0xFF60A5FA)
            return true
        }
        if (item.category == ItemCategory.SCROLL_ID) {
            groundDrops.remove(drop)
            hero = hero.copy(idScrolls = (hero.idScrolls + 1).coerceAtMost(40))
            addFloatingText(drop.x, drop.y - 0.5, "+1 ID Scroll", 0xFF60A5FA)
            return true
        }
        // Potions auto-fill open belt slots first
        if (item.category.isPotion) {
            val openBeltIdx = hero.belt.indexOfFirst { it == null }
            if (openBeltIdx >= 0) {
                val updatedBelt = hero.belt.toMutableList()
                updatedBelt[openBeltIdx] = item
                groundDrops.remove(drop)
                hero = hero.copy(belt = updatedBelt)
                addFloatingText(drop.x, drop.y - 0.5, item.name, 0xFF4ADE80)
                return true
            }
        }
        if (hero.inventory.size >= MAX_INVENTORY_ITEMS) {
            showBanner("Inventory full ($MAX_INVENTORY_ITEMS/$MAX_INVENTORY_ITEMS)! Use Town Portal to stash or sell.")
            return false
        }
        groundDrops.remove(drop)
        hero = hero.copy(inventory = hero.inventory + item)
        emitCue(SoundCue.GOLD_PICKUP)
        addFloatingText(drop.x, drop.y - 0.5, item.displayTitle, 0xFFE2E8F0)
        return true
    }

    private fun interactWithProp(prop: WorldProp) {
        when (prop.kind) {
            PropKind.WAYPOINT -> {
                hero = hero.copy(unlockedWaypoints = hero.unlockedWaypoints + dungeon.zone.id)
                pendingTownService = TownServiceRequest.WAYPOINT
                showBanner("Waypoint Activated: ${dungeon.zone.name}")
            }
            PropKind.NEXT_PORTAL, PropKind.PREV_PORTAL, PropKind.COW_PORTAL -> {
                val dest = prop.targetZoneId ?: return
                travelToZone(dest)
                emitCue(SoundCue.PORTAL_OPEN)
                showBanner("Entered ${dungeon.zone.name}")
            }
            PropKind.TOWN_PORTAL -> {
                openTownPortal()
            }
            PropKind.NPC_CAIN -> pendingTownService = TownServiceRequest.CAIN
            PropKind.NPC_HEALER -> pendingTownService = TownServiceRequest.HEALER
            PropKind.NPC_BLACKSMITH -> pendingTownService = TownServiceRequest.BLACKSMITH
            PropKind.NPC_GAMBLER -> pendingTownService = TownServiceRequest.GAMBLER
            PropKind.NPC_MERC -> pendingTownService = TownServiceRequest.MERCENARY
            PropKind.STASH_CHEST -> pendingTownService = TownServiceRequest.STASH
            PropKind.CHEST, PropKind.BARREL -> {
                if (prop.used) return
                val idx = props.indexOfFirst { it.id == prop.id }
                if (idx >= 0) props[idx] = prop.copy(used = true)
                val derived = StatCalculator.compute(hero, buffs.toHeroBuffs())
                val loot = LootGenerator.rollMonsterLoot(
                    monsterLevel = dungeon.zone.areaLevel,
                    difficulty = hero.difficulty,
                    magicFindPct = derived.magicFindPct + 35,
                    isElite = prop.kind == PropKind.CHEST,
                    isBoss = false,
                    rng = rng
                )
                loot.forEachIndexed { i, item ->
                    groundDrops.add(GroundDrop(LootGenerator.newId(), prop.x + (i - 0.5) * 0.6, prop.y + 0.5, item = item))
                }
                groundDrops.add(GroundDrop(LootGenerator.newId(), prop.x, prop.y + 0.6, goldAmount = rng.nextInt(25, 90) + dungeon.zone.areaLevel * 4))
                emitCue(SoundCue.LOOT_DROP)
                addFloatingText(prop.x, prop.y - 0.5, if (prop.kind == PropKind.CHEST) "Chest Opened!" else "Smashed!", 0xFFFACC15)
            }
            PropKind.SHRINE_EXPERIENCE,
            PropKind.SHRINE_COMBAT,
            PropKind.SHRINE_ARMOR,
            PropKind.SHRINE_RESIST,
            PropKind.SHRINE_MANA,
            PropKind.SHRINE_SKILL,
            PropKind.SHRINE_GEM -> activateShrine(prop)
        }
    }

    private fun activateShrine(prop: WorldProp) {
        if (prop.used) return
        val idx = props.indexOfFirst { it.id == prop.id }
        if (idx >= 0) props[idx] = prop.copy(used = true)
        emitCue(SoundCue.SHRINE_ACTIVATE)
        effects.add(VisualEffect(LootGenerator.newId(), "ring", prop.x, prop.y, radius = 2.6, colorHex = 0xFFFACC15, durationSec = 0.5))

        when (prop.kind) {
            PropKind.SHRINE_EXPERIENCE -> buffs = buffs.copy(shrineName = "Experience (+50% XP)", shrineSec = 90.0, shrineXpMult = 1.5)
            PropKind.SHRINE_COMBAT -> buffs = buffs.copy(shrineName = "Combat (+200 AR)", shrineSec = 90.0, shrineCombatAr = 200)
            PropKind.SHRINE_ARMOR -> buffs = buffs.copy(shrineName = "Armor (+100% Def)", shrineSec = 90.0, shrineArmorPct = 100)
            PropKind.SHRINE_RESIST -> buffs = buffs.copy(shrineName = "Resist (+50% All Res)", shrineSec = 90.0, shrineResist = 50)
            PropKind.SHRINE_MANA -> buffs = buffs.copy(shrineName = "Mana Recharge (+250%)", shrineSec = 90.0, shrineManaMult = 3.5)
            PropKind.SHRINE_SKILL -> buffs = buffs.copy(shrineName = "Skill Shrine (+2 All Skills)", shrineSec = 90.0, shrineSkillBonus = 2)
            PropKind.SHRINE_GEM -> {
                val gem = LootGenerator.generateGemDrop(dungeon.zone.areaLevel + 12, rng)
                groundDrops.add(GroundDrop(LootGenerator.newId(), prop.x, prop.y + 0.6, item = gem))
                showBanner("Gem Shrine blessed you with ${gem.name}!")
                return
            }
            else -> Unit
        }
        showBanner("Shrine Active: ${buffs.shrineName}")
    }

    private fun loadZone(zoneId: String, preserveTownPortal: Boolean) {
        zoneEpoch++
        val zone = WorldCatalog.zoneById[zoneId] ?: WorldCatalog.zoneById.getValue("act1_town")
        dungeon = generateZoneDungeon(zone.id, hero.difficulty)
        playerX = dungeon.spawnX
        playerY = dungeon.spawnY
        tapTargetX = null
        tapTargetY = null
        monsters.clear()
        projectiles.clear()
        hazards.clear()
        groundDrops.clear()
        effects.clear()
        floatingTexts.clear()
        exploredTiles.clear()
        props.clear()
        props.addAll(dungeon.props)

        if (!preserveTownPortal) {
            townPortalReturnZoneId = null
            townPortalOpenedInTown = false
        }
        if (zone.isTown && townPortalOpenedInTown && townPortalReturnZoneId != null) {
            props.add(WorldProp("active_tp", PropKind.TOWN_PORTAL, dungeon.spawnX - 1.5, dungeon.spawnY + 1.5))
        }
        if (zone.id == "act1_town" && cowPortalActiveInAct1) {
            props.add(WorldProp("cow_portal", PropKind.COW_PORTAL, dungeon.spawnX + 1.8, dungeon.spawnY - 1.2, targetZoneId = "secret_cow_level"))
        }

        // Spawn monsters scaled by Difficulty & Elite modifiers
        dungeon.monsterSpawns.forEach { plan ->
            val arch = WorldCatalog.monsters[plan.archetypeId] ?: return@forEach
            val mlvl = (zone.areaLevel + hero.difficulty.monsterLevelBonus +
                (if (plan.isUniqueElite) 3 else if (plan.isChampion) 2 else 0)).coerceAtLeast(1)
            val hpMult = hero.difficulty.monsterHpMultiplier *
                (if (plan.isUniqueElite) 2.2 else if (plan.isChampion) 1.55 else 1.0)
            val dmgMult = hero.difficulty.monsterDamageMultiplier *
                (if (plan.modifiers.contains(EliteModifier.EXTRA_STRONG)) 1.45 else 1.0)
            val maxHp = arch.baseHp * hpMult
            val title = plan.eliteTitle ?: if (plan.isChampion) "Champion ${arch.name}" else arch.name
            monsters.add(
                ActiveMonster(
                    id = LootGenerator.newId(),
                    archetype = arch,
                    displayName = title,
                    level = mlvl,
                    x = plan.x,
                    y = plan.y,
                    hp = maxHp,
                    maxHp = maxHp,
                    damageMin = arch.baseDamageMin * dmgMult,
                    damageMax = arch.baseDamageMax * dmgMult,
                    defense = (arch.baseDefense * (1.0 + hero.difficulty.ordinal * 0.7)).toInt(),
                    xpReward = (arch.baseXp * hero.difficulty.xpMultiplier * (if (plan.isUniqueElite) 3.0 else if (plan.isChampion) 2.0 else 1.0)).toLong(),
                    isChampion = plan.isChampion,
                    isUniqueElite = plan.isUniqueElite,
                    modifiers = plan.modifiers
                )
            )
        }

        // Unlock Waypoint automatically in Town
        if (zone.isTown) {
            hero = hero.copy(unlockedWaypoints = hero.unlockedWaypoints + zone.id)
        }
        // Activate zone's quest if it was locked
        val qId = zone.questId
        if (qId != null) {
            val existing = hero.quests[qId]
            if (existing != null && existing.status == QuestStatus.LOCKED) {
                val updatedQuests = hero.quests.toMutableMap()
                updatedQuests[qId] = existing.copy(status = QuestStatus.ACTIVE)
                hero = hero.copy(quests = updatedQuests)
            }
        }

        // Reposition summons & mercenary beside hero
        minions.forEachIndexed { idx, m ->
            m.x = playerX + cos(idx * 1.2) * 0.9
            m.y = playerY + sin(idx * 1.2) * 0.9
        }
        syncMercenaryMinion()
        revealFogAround(playerX, playerY)
    }

    private fun syncMercenaryMinion() {
        minions.removeAll { it.kind == "mercenary" }
        val merc = hero.mercenary
        if (merc.hired && merc.alive) {
            val gearHp = (merc.armor?.effectiveStats?.life ?: 0) + (merc.helm?.effectiveStats?.life ?: 0)
            val gearMin = merc.weapon?.effectiveStats?.minDamage ?: 8
            val gearMax = merc.weapon?.effectiveStats?.maxDamage ?: 16
            val maxHp = (95.0 + merc.level * 18.0 + gearHp)
            minions.add(
                ActiveMinion(
                    id = "merc_active",
                    name = merc.name,
                    kind = "mercenary",
                    x = playerX - 0.9,
                    y = playerY + 0.7,
                    hp = maxHp,
                    maxHp = maxHp,
                    damageMin = (gearMin + merc.level * 2.2),
                    damageMax = (gearMax + merc.level * 3.5),
                    isRanged = merc.type.actOrigin == 1 || merc.type.actOrigin == 3,
                    colorHex = 0xFF38BDF8
                )
            )
        }
    }

    private fun revealFogAround(x: Double, y: Double) {
        val cx = x.toInt()
        val cy = y.toInt()
        val r = 6
        for (dy in -r..r) {
            for (dx in -r..r) {
                val tx = cx + dx
                val ty = cy + dy
                if (tx in 0 until dungeon.width && ty in 0 until dungeon.height && dx * dx + dy * dy <= r * r) {
                    exploredTiles.add(ty * dungeon.width + tx)
                }
            }
        }
    }

    private fun generateZoneDungeon(zoneId: String, difficulty: Difficulty): GeneratedDungeon {
        val zone = WorldCatalog.zoneById[zoneId] ?: WorldCatalog.zoneById.getValue("act1_town")
        val seed = (zone.id.hashCode().toLong() shl 16) xor (difficulty.ordinal.toLong() * 7919L) xor 0x5A17C3L
        return DungeonGenerator.generate(zone, difficulty, seed)
    }

    private fun findNearestEnemy(maxRange: Double): ActiveMonster? =
        monsters.filter { it.alive && hypot(it.x - playerX, it.y - playerY) <= maxRange }
            .minByOrNull { hypot(it.x - playerX, it.y - playerY) }

    private fun addFloatingText(x: Double, y: Double, text: String, colorHex: Long) {
        if (floatingTexts.size > 36) floatingTexts.removeAt(0)
        floatingTexts.add(FloatingText(LootGenerator.newId(), x, y, text, colorHex))
    }

    private fun showBanner(message: String) {
        statusBanner = message
        statusBannerTimer = 3.2
    }

    private fun emitCue(cue: SoundCue) {
        if (pendingCues.size < 8) pendingCues.add(cue)
    }

    private fun damageColorHex(type: DamageType): Long = when (type) {
        DamageType.PHYSICAL -> 0xFFF8FAFC
        DamageType.FIRE -> 0xFFF97316
        DamageType.COLD -> 0xFF38BDF8
        DamageType.LIGHTNING -> 0xFFFDE047
        DamageType.POISON -> 0xFF4ADE80
        DamageType.MAGIC -> 0xFFC084FC
    }

    companion object {
        const val MAX_INVENTORY_ITEMS = 40
    }
}
