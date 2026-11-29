package com.denberg28.buildmaker.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.denberg28.buildmaker.BuildMakerApp
import com.denberg28.buildmaker.content.ItemCatalog
import com.denberg28.buildmaker.content.SkillCatalog
import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.data.SoundSynth
import com.denberg28.buildmaker.domain.EquipmentAndCrafting
import com.denberg28.buildmaker.domain.GameEngine
import com.denberg28.buildmaker.domain.HoradricCubeEngine
import com.denberg28.buildmaker.domain.LootGenerator
import com.denberg28.buildmaker.domain.SoundCue
import com.denberg28.buildmaker.domain.StatCalculator
import com.denberg28.buildmaker.domain.TownServiceRequest
import com.denberg28.buildmaker.domain.WorldSnapshot
import com.denberg28.buildmaker.model.AccountSaveStore
import com.denberg28.buildmaker.model.Difficulty
import com.denberg28.buildmaker.model.EquipSlot
import com.denberg28.buildmaker.model.GameItem
import com.denberg28.buildmaker.model.HeroClass
import com.denberg28.buildmaker.model.HeroSave
import com.denberg28.buildmaker.model.ItemCategory
import com.denberg28.buildmaker.model.MercenaryState
import com.denberg28.buildmaker.model.MercenaryType
import com.denberg28.buildmaker.model.QuestStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// UI — Active floating gothic panel state
enum class ActiveModal {
    NONE,
    CHARACTER,
    INVENTORY,
    SKILLS,
    QUESTS,
    WAYPOINTS,
    HORADRIC_CUBE,
    FORGE,
    TOWN_CAIN,
    TOWN_HEALER,
    TOWN_BLACKSMITH,
    TOWN_GAMBLER,
    TOWN_MERCENARY,
    TOWN_STASH
}

data class GameUiState(
    val account: AccountSaveStore = AccountSaveStore(),
    val activeHeroId: String? = null,
    val snapshot: WorldSnapshot? = null,
    val activeModal: ActiveModal = ActiveModal.NONE,
    val showAutomap: Boolean = true,
    val soundMuted: Boolean = false,
    val ambientMuted: Boolean = false,
    val vendorStock: List<GameItem> = emptyList(),
    val toastMessage: String? = null,
    val exportedJsonPreview: String? = null
)

// State — Central ViewModel owning the 60 FPS ARPG loop, modals, town NPCs, and atomic save sync
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as BuildMakerApp).saveRepository
    private val soundSynth = SoundSynth()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var engine: GameEngine? = null
    private var loopJob: Job? = null
    private var paused: Boolean = false
    private var autoSaveCounter: Int = 0

    init {
        val loaded = repository.loadAccount()
        _uiState.update {
            it.copy(
                account = loaded.store,
                toastMessage = loaded.recoveryNotice
            )
        }
    }

    // ==================== LIFECYCLE & LOOP ====================

    private var holdingPrimaryAttack: Boolean = false

    fun onHostPause() {
        paused = true
        holdingPrimaryAttack = false
        engine?.stopMovement()
        soundSynth.pauseAmbient()
        persistActiveHero()
    }

    fun onHostResume() {
        paused = false
        soundSynth.resumeAmbient()
    }

    override fun onCleared() {
        persistActiveHero()
        loopJob?.cancel()
        soundSynth.release()
        super.onCleared()
    }

    private fun startSimulationLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000.0).coerceIn(0.008, 0.06)
                lastNs = now

                val eng = engine
                val modalOpen = _uiState.value.activeModal != ActiveModal.NONE
                if (eng != null && !paused && !modalOpen) {
                    if (holdingPrimaryAttack) {
                        eng.castPrimaryAttack()
                    }
                    val tickResult = runCatching { eng.tick(dt) }
                    val snap = tickResult.getOrNull()
                    if (snap != null) {
                        snap.soundCues.forEach { soundSynth.play(it) }
                        val townReq = eng.consumePendingTownService()
                        val nextModal = when (townReq) {
                            TownServiceRequest.CAIN -> ActiveModal.TOWN_CAIN
                            TownServiceRequest.HEALER -> ActiveModal.TOWN_HEALER
                            TownServiceRequest.BLACKSMITH -> {
                                refreshVendorStock(snap.hero)
                                ActiveModal.TOWN_BLACKSMITH
                            }
                            TownServiceRequest.GAMBLER -> ActiveModal.TOWN_GAMBLER
                            TownServiceRequest.MERCENARY -> ActiveModal.TOWN_MERCENARY
                            TownServiceRequest.STASH -> ActiveModal.TOWN_STASH
                            TownServiceRequest.WAYPOINT -> ActiveModal.WAYPOINTS
                            null -> _uiState.value.activeModal
                        }
                        if (nextModal != ActiveModal.NONE) {
                            eng.stopMovement()
                            holdingPrimaryAttack = false
                        }
                        _uiState.update { it.copy(snapshot = snap, activeModal = nextModal) }
                        autoSaveCounter++
                        if (autoSaveCounter >= 300) {
                            autoSaveCounter = 0
                            persistActiveHeroAsync(snap.hero)
                        }
                    } else {
                        val err = tickResult.exceptionOrNull()
                        showToast("Recovered simulation tick (${err?.javaClass?.simpleName ?: "error"})")
                    }
                }
                delay(16L)
            }
        }
    }

    // ==================== CHARACTER ROSTER ====================

    fun createHero(name: String, heroClass: HeroClass, hardcore: Boolean) {
        val newHero = LootGenerator.createNewHero(name, heroClass, hardcore)
        val updatedStore = repository.upsertHero(newHero)
        _uiState.update { it.copy(account = updatedStore, toastMessage = "Created ${newHero.name} (${heroClass.displayName})") }
        enterGameWithHero(newHero.id)
    }

    fun deleteHero(heroId: String) {
        val updatedStore = repository.deleteHero(heroId)
        _uiState.update { it.copy(account = updatedStore, toastMessage = "Hero removed from roster.") }
    }

    fun enterGameWithHero(heroId: String) {
        val hero = _uiState.value.account.characters.firstOrNull { it.id == heroId } ?: return
        val newEngine = GameEngine(hero)
        engine = newEngine
        holdingPrimaryAttack = false
        refreshVendorStock(hero)
        val snap = newEngine.tick(0.0)
        _uiState.update {
            it.copy(
                activeHeroId = hero.id,
                snapshot = snap,
                activeModal = ActiveModal.NONE
            )
        }
        soundSynth.startAmbientLoop()
        startSimulationLoop()
    }

    fun exitToTitleScreen() {
        holdingPrimaryAttack = false
        engine?.stopMovement()
        persistActiveHero()
        soundSynth.stopAmbientLoop()
        loopJob?.cancel()
        engine = null
        _uiState.update {
            it.copy(
                activeHeroId = null,
                snapshot = null,
                activeModal = ActiveModal.NONE
            )
        }
    }

    fun exportHeroBuildJson(heroId: String) {
        val hero = _uiState.value.account.characters.firstOrNull { it.id == heroId } ?: return
        val json = repository.exportHeroJson(hero)
        _uiState.update { it.copy(exportedJsonPreview = json) }
    }

    fun dismissExportPreview() {
        _uiState.update { it.copy(exportedJsonPreview = null) }
    }

    fun importHeroBuildJson(rawJson: String) {
        repository.parseImportedHeroJson(rawJson).fold(
            onSuccess = { imported ->
                val store = repository.upsertHero(imported)
                _uiState.update { it.copy(account = store, toastMessage = "Imported hero build: ${imported.name} (Lv ${imported.level})") }
            },
            onFailure = { err ->
                _uiState.update { it.copy(toastMessage = "Import failed: ${err.message}") }
            }
        )
    }

    // ==================== LIVE GAMEPLAY CONTROLS ====================

    fun setJoystick(dx: Double, dy: Double) {
        engine?.setJoystickVector(dx, dy)
    }

    fun stopMovement() {
        engine?.stopMovement()
    }

    fun tapWorld(worldX: Double, worldY: Double) {
        engine?.setTapDestination(worldX, worldY)
    }

    fun primaryAttack() {
        engine?.castPrimaryAttack()
    }

    fun setHoldingAttack(holding: Boolean) {
        holdingPrimaryAttack = holding
        if (holding) engine?.castPrimaryAttack()
    }

    fun castSkill(skillId: String) {
        engine?.castSkill(skillId)
    }

    fun useBeltSlot(index: Int) {
        engine?.useBeltSlot(index)
    }

    fun interactNearest() {
        engine?.interactNearest()
    }

    fun openTownPortal() {
        engine?.stopMovement()
        engine?.openTownPortal()
        persistActiveHero()
    }

    fun toggleRunWalk() {
        engine?.toggleRunWalk()
    }

    fun toggleAutomap() {
        _uiState.update { it.copy(showAutomap = !it.showAutomap) }
    }

    fun toggleMute() {
        val next = !_uiState.value.soundMuted
        soundSynth.muted = next
        if (next) soundSynth.pauseAmbient() else soundSynth.resumeAmbient()
        _uiState.update { it.copy(soundMuted = next) }
    }

    fun toggleAmbient() {
        val next = !_uiState.value.ambientMuted
        soundSynth.ambientMuted = next
        _uiState.update { it.copy(ambientMuted = next) }
    }

    private fun persistActiveHeroAsync(heroSnapshot: HeroSave) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val updatedStore = repository.upsertHero(heroSnapshot)
                _uiState.update { it.copy(account = updatedStore) }
            }
        }
    }

    fun openModal(modal: ActiveModal) {
        holdingPrimaryAttack = false
        engine?.stopMovement()
        if (modal == ActiveModal.TOWN_BLACKSMITH) {
            engine?.let { refreshVendorStock(it.hero) }
        }
        _uiState.update { it.copy(activeModal = modal) }
    }

    fun closeModal() {
        _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
        persistActiveHero()
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // ==================== CHARACTER STATS & SKILLS ====================

    fun spendStatPoint(stat: String) {
        mutateHero { hero ->
            if (hero.unspentStatPoints <= 0) return@mutateHero hero
            val updated = when (stat) {
                "STR" -> hero.copy(baseStr = hero.baseStr + 1, unspentStatPoints = hero.unspentStatPoints - 1)
                "DEX" -> hero.copy(baseDex = hero.baseDex + 1, unspentStatPoints = hero.unspentStatPoints - 1)
                "VIT" -> hero.copy(baseVit = hero.baseVit + 1, unspentStatPoints = hero.unspentStatPoints - 1)
                "ENE" -> hero.copy(baseEne = hero.baseEne + 1, unspentStatPoints = hero.unspentStatPoints - 1)
                else -> hero
            }
            updated
        }
    }

    fun spendSkillPoint(skillId: String) {
        val skill = SkillCatalog.get(skillId) ?: return
        mutateHero { hero ->
            val err = StatCalculator.canUnlockSkill(hero, skill)
            if (err != null) {
                showToast(err)
                return@mutateHero hero
            }
            val newRanks = hero.skillRanks.toMutableMap()
            newRanks[skillId] = (newRanks[skillId] ?: 0) + 1
            val hotbar = hero.hotbarSkillIds.toMutableList()
            if (skill.kind != com.denberg28.buildmaker.content.SkillKind.PASSIVE &&
                skill.kind != com.denberg28.buildmaker.content.SkillKind.AURA &&
                skillId !in hotbar && hotbar.size < 4
            ) {
                hotbar.add(skillId)
            }
            hero.copy(
                skillRanks = newRanks,
                unspentSkillPoints = hero.unspentSkillPoints - 1,
                hotbarSkillIds = hotbar
            )
        }
    }

    fun bindSkillToHotbar(skillId: String, slotIndex: Int) {
        if (slotIndex !in 0..3) return
        val skill = SkillCatalog.get(skillId) ?: return
        mutateHero { hero ->
            if ((hero.skillRanks[skillId] ?: 0) <= 0 &&
                !(skillId == "sor_teleport" && StatCalculator.compute(hero).grantsTeleportFromGear)
            ) {
                showToast("Invest at least 1 point in ${skill.name} first.")
                return@mutateHero hero
            }
            if (skill.kind == com.denberg28.buildmaker.content.SkillKind.AURA) {
                showToast("Active Aura set to ${skill.name}.")
                return@mutateHero hero.copy(activeAuraId = skillId)
            }
            val list = hero.hotbarSkillIds.toMutableList()
            while (list.size <= slotIndex) list.add("")
            list.removeAll { it == skillId }
            while (list.size <= slotIndex) list.add("")
            list[slotIndex] = skillId
            showToast("Bound ${skill.name} to Skill Slot ${slotIndex + 1}.")
            hero.copy(hotbarSkillIds = list.filter { it.isNotBlank() }.take(4))
        }
    }

    // ==================== INVENTORY, EQUIPMENT, WEAPON SWAP & SOCKETING ====================

    fun identifyItem(itemId: String) {
        mutateHero { hero ->
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            if (item.identified) return@mutateHero hero
            if (hero.idScrolls <= 0) {
                showToast("No Scroll of Identify! Visit Deckard Cain in town for free identification.")
                return@mutateHero hero
            }
            val updatedInv = hero.inventory.toMutableList()
            updatedInv[idx] = item.copy(identified = true)
            showToast("Identified: ${item.name}")
            hero.copy(inventory = updatedInv, idScrolls = hero.idScrolls - 1)
        }
    }

    fun equipItem(itemId: String) {
        mutateHero { hero ->
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            val derived = StatCalculator.compute(hero)
            val err = StatCalculator.canEquip(hero, derived, item)
            if (err != null) {
                showToast(err)
                return@mutateHero hero
            }
            val targetSlot = when (item.category) {
                ItemCategory.RING -> if (!hero.equipped.containsKey(EquipSlot.RING_LEFT)) EquipSlot.RING_LEFT else EquipSlot.RING_RIGHT
                else -> item.category.targetSlot ?: return@mutateHero hero
            }
            val updatedInv = hero.inventory.toMutableList()
            updatedInv.removeAt(idx)
            val updatedEq = hero.equipped.toMutableMap()
            val prev = updatedEq.put(targetSlot, item)
            if (prev != null) updatedInv.add(prev)

            // Resize belt capacity if belt changed
            var updatedBelt = hero.belt
            if (targetSlot == EquipSlot.BELT) {
                val cap = (item.effectiveStats.beltSlots.coerceIn(4, 16))
                updatedBelt = List(cap) { i -> hero.belt.getOrNull(i) }
            }
            showToast("Equipped ${item.name}")
            hero.copy(equipped = updatedEq, inventory = updatedInv, belt = updatedBelt)
        }
    }

    fun unequipSlot(slot: EquipSlot) {
        mutateHero { hero ->
            val item = hero.equipped[slot] ?: return@mutateHero hero
            if (hero.inventory.size >= GameEngine.MAX_INVENTORY_ITEMS) {
                showToast("Inventory full.")
                return@mutateHero hero
            }
            val updatedEq = hero.equipped.toMutableMap()
            updatedEq.remove(slot)
            hero.copy(equipped = updatedEq, inventory = hero.inventory + item)
        }
    }

    fun swapWeaponSet() {
        mutateHero { hero ->
            val eq = hero.equipped.toMutableMap()
            val curMain = eq.remove(EquipSlot.MAIN_HAND)
            val curOff = eq.remove(EquipSlot.OFF_HAND)
            if (hero.swapMainHand != null) eq[EquipSlot.MAIN_HAND] = hero.swapMainHand
            if (hero.swapOffHand != null) eq[EquipSlot.OFF_HAND] = hero.swapOffHand
            val nextSet = if (hero.activeWeaponSet == 0) 1 else 0
            showToast("Swapped to Weapon Set ${if (nextSet == 0) "I" else "II"}")
            hero.copy(
                activeWeaponSet = nextSet,
                equipped = eq,
                swapMainHand = curMain,
                swapOffHand = curOff
            )
        }
    }

    fun movePotionToBelt(itemId: String) {
        mutateHero { hero ->
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            if (!item.category.isPotion) return@mutateHero hero
            val openBelt = hero.belt.indexOfFirst { it == null }
            if (openBelt < 0) {
                showToast("Belt slots are full.")
                return@mutateHero hero
            }
            val inv = hero.inventory.toMutableList().apply { removeAt(idx) }
            val belt = hero.belt.toMutableList().apply { this[openBelt] = item }
            hero.copy(inventory = inv, belt = belt)
        }
    }

    fun socketItemFromInventory(targetId: String, insertableId: String, targetIsEquippedSlot: EquipSlot? = null) {
        mutateHero { hero ->
            val insIdx = hero.inventory.indexOfFirst { it.id == insertableId }
            if (insIdx < 0) return@mutateHero hero
            val insertable = hero.inventory[insIdx]

            val target = if (targetIsEquippedSlot != null) {
                hero.equipped[targetIsEquippedSlot]
            } else {
                hero.inventory.firstOrNull { it.id == targetId }
            } ?: return@mutateHero hero

            val res = HoradricCubeEngine.socketItem(target, insertable)
            showToast(res.message)
            if (!res.success || res.updatedItem == null) return@mutateHero hero

            val updatedInv = hero.inventory.toMutableList()
            updatedInv.removeAll { it.id == insertableId }

            if (targetIsEquippedSlot != null) {
                val updatedEq = hero.equipped.toMutableMap()
                updatedEq[targetIsEquippedSlot] = res.updatedItem
                hero.copy(equipped = updatedEq, inventory = updatedInv)
            } else {
                val tIdx = updatedInv.indexOfFirst { it.id == targetId }
                if (tIdx >= 0) updatedInv[tIdx] = res.updatedItem
                hero.copy(inventory = updatedInv)
            }
        }
    }

    fun dropItem(itemId: String) {
        mutateHero { hero ->
            hero.copy(inventory = hero.inventory.filterNot { it.id == itemId })
        }
    }

    // ==================== HORADRIC CUBE ====================

    fun moveInventoryToCube(itemId: String) {
        mutateHero { hero ->
            if (hero.cubeItems.size >= 12) {
                showToast("Horadric Cube is full (max 12 items).")
                return@mutateHero hero
            }
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            val inv = hero.inventory.toMutableList().apply { removeAt(idx) }
            hero.copy(inventory = inv, cubeItems = hero.cubeItems + item)
        }
    }

    fun addTpScrollToCube() {
        mutateHero { hero ->
            if (hero.tpScrolls <= 0) {
                showToast("No Town Portal Scrolls available.")
                return@mutateHero hero
            }
            val scroll = GameItem(LootGenerator.newId(), "scroll_tp", "Scroll of Town Portal", "Scroll of Town Portal", ItemCategory.SCROLL_TP, com.denberg28.buildmaker.model.ItemRarity.CONSUMABLE, goldValue = 50)
            hero.copy(tpScrolls = hero.tpScrolls - 1, cubeItems = hero.cubeItems + scroll)
        }
    }

    fun moveCubeToInventory(itemId: String) {
        mutateHero { hero ->
            val idx = hero.cubeItems.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.cubeItems[idx]
            val cube = hero.cubeItems.toMutableList().apply { removeAt(idx) }
            if (item.category == ItemCategory.SCROLL_TP) {
                return@mutateHero hero.copy(cubeItems = cube, tpScrolls = hero.tpScrolls + 1)
            }
            hero.copy(cubeItems = cube, inventory = hero.inventory + item)
        }
    }

    fun transmuteCube() {
        mutateHero { hero ->
            val inAct1Town = hero.currentZoneId == "act1_town"
            val result = HoradricCubeEngine.transmute(hero.cubeItems, inAct1Town)
            showToast(result.message)
            if (!result.success) return@mutateHero hero
            if (result.opensCowPortal) {
                engine?.openCowPortalInAct1Town()
            }
            hero.copy(cubeItems = result.outputItems)
        }
    }

    // ==================== TOWN SERVICES (CAIN, AKARA, BLACKSMITH, GAMBLER, MERC, STASH) ====================

    fun cainIdentifyAll() {
        mutateHero { hero ->
            var count = 0
            val identifiedInv = hero.inventory.map {
                if (!it.identified) {
                    count++
                    it.copy(identified = true)
                } else it
            }
            showToast(if (count > 0) "Deckard Cain identified $count item(s) for free!" else "All items in your pack are already identified.")
            hero.copy(inventory = identifiedInv)
        }
    }

    fun healerFullRestore() {
        mutateHero { hero ->
            val stats = StatCalculator.compute(hero)
            showToast("Life, Mana, and Stamina fully restored!")
            hero.copy(currentHp = stats.maxLife, currentMana = stats.maxMana, currentStamina = stats.maxStamina)
        }
    }

    fun buyConsumable(kind: String) {
        mutateHero { hero ->
            val tier = when {
                hero.level >= 32 -> 4
                hero.level >= 18 -> 3
                hero.level >= 8 -> 2
                else -> 1
            }
            val (cost, updated) = when (kind) {
                "HP" -> {
                    val pot = ItemCatalog.createPotion(ItemCategory.POTION_HEALTH, LootGenerator.newId(), tier)
                    pot.goldValue to addPotionToBeltOrInv(hero, pot)
                }
                "MP" -> {
                    val pot = ItemCatalog.createPotion(ItemCategory.POTION_MANA, LootGenerator.newId(), tier)
                    pot.goldValue to addPotionToBeltOrInv(hero, pot)
                }
                "TP" -> 50 to hero.copy(tpScrolls = (hero.tpScrolls + 1).coerceAtMost(40))
                "ID" -> 40 to hero.copy(idScrolls = (hero.idScrolls + 1).coerceAtMost(40))
                else -> return@mutateHero hero
            }
            if (hero.gold < cost) {
                showToast("Need $cost Gold.")
                return@mutateHero hero
            }
            updated.copy(gold = hero.gold - cost)
        }
    }

    fun respecStatsAndSkills() {
        mutateHero { hero ->
            if (hero.respecsRemaining <= 0) {
                showToast("No Respecs remaining. Complete Den of Evil or earn quest rewards.")
                return@mutateHero hero
            }
            val totalStatPts = (hero.level - 1) * 5 + (if (hero.quests["q_lam_esen"]?.status == QuestStatus.REWARD_CLAIMED) 5 else 0)
            val bonusQuestSkills = (if (hero.quests["q_den_of_evil"]?.status == QuestStatus.REWARD_CLAIMED) 1 else 0) +
                (if (hero.quests["q_radament"]?.status == QuestStatus.REWARD_CLAIMED) 1 else 0) +
                (if (hero.quests["q_izual"]?.status == QuestStatus.REWARD_CLAIMED) 2 else 0)
            val totalSkillPts = hero.level + bonusQuestSkills
            val cls = hero.heroClass
            showToast("All Stats & Skills reset! ($totalStatPts Stat Pts, $totalSkillPts Skill Pts)")
            hero.copy(
                baseStr = cls.baseStr,
                baseDex = cls.baseDex,
                baseVit = cls.baseVit,
                baseEne = cls.baseEne,
                unspentStatPoints = totalStatPts,
                unspentSkillPoints = totalSkillPts,
                skillRanks = emptyMap(),
                hotbarSkillIds = emptyList(),
                activeAuraId = null,
                respecsRemaining = hero.respecsRemaining - 1
            )
        }
    }

    fun repairAllEquipped() {
        mutateHero { hero ->
            val cost = 75
            if (hero.gold < cost) {
                showToast("Need $cost Gold to repair gear.")
                return@mutateHero hero
            }
            val repaired = hero.equipped.mapValues { (_, item) -> item.copy(durability = item.maxDurability) }
            showToast("All equipped gear repaired to full durability.")
            hero.copy(equipped = repaired, gold = hero.gold - cost)
        }
    }

    fun larzukAddSockets(itemId: String) {
        mutateHero { hero ->
            if (hero.socketRewardsRemaining <= 0) {
                showToast("Complete Siege on Harrogath (Act V) to earn Larzuk's Socket Reward.")
                return@mutateHero hero
            }
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            val maxSock = ItemCatalog.baseById[item.baseId]?.maxSockets ?: 0
            if (maxSock <= 0 || item.sockets > 0) {
                showToast("${item.name} cannot receive Larzuk sockets.")
                return@mutateHero hero
            }
            val added = if (item.rarity == com.denberg28.buildmaker.model.ItemRarity.NORMAL || item.rarity == com.denberg28.buildmaker.model.ItemRarity.SUPERIOR) maxSock else 1
            val inv = hero.inventory.toMutableList()
            inv[idx] = item.copy(sockets = added, name = "${item.name} [$added]")
            showToast("Larzuk punched $added socket(s) into ${item.name}!")
            hero.copy(inventory = inv, socketRewardsRemaining = hero.socketRewardsRemaining - 1)
        }
    }

    fun buyVendorItem(itemId: String) {
        val item = _uiState.value.vendorStock.firstOrNull { it.id == itemId } ?: return
        mutateHero { hero ->
            val price = (item.goldValue * 2).coerceAtLeast(50)
            if (hero.gold < price) {
                showToast("Need $price Gold.")
                return@mutateHero hero
            }
            if (hero.inventory.size >= GameEngine.MAX_INVENTORY_ITEMS) {
                showToast("Inventory is full.")
                return@mutateHero hero
            }
            _uiState.update { it.copy(vendorStock = it.vendorStock.filterNot { v -> v.id == itemId }) }
            showToast("Purchased ${item.name}")
            hero.copy(gold = hero.gold - price, inventory = hero.inventory + item)
        }
    }

    fun sellInventoryItem(itemId: String) {
        mutateHero { hero ->
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            val payout = (item.goldValue / 2).coerceAtLeast(10)
            val inv = hero.inventory.toMutableList().apply { removeAt(idx) }
            soundSynth.play(SoundCue.GOLD_PICKUP)
            showToast("Sold ${item.displayTitle} (+${payout}g)")
            hero.copy(gold = hero.gold + payout, inventory = inv)
        }
    }

    fun sellAllJunk() {
        mutateHero { hero ->
            val junk = hero.inventory.filter { EquipmentAndCrafting.isJunkItem(it) }
            if (junk.isEmpty()) {
                showToast("No Normal/Magic junk to sell.")
                return@mutateHero hero
            }
            val payout = junk.sumOf { (it.goldValue / 2).coerceAtLeast(10) }
            val junkIds = junk.map { it.id }.toSet()
            soundSynth.play(SoundCue.GOLD_PICKUP)
            showToast("Sold ${junk.size} junk item(s) (+${payout}g)")
            hero.copy(gold = hero.gold + payout, inventory = hero.inventory.filterNot { it.id in junkIds })
        }
    }

    fun autoEquipBestGear() {
        mutateHero { hero ->
            val result = EquipmentAndCrafting.autoEquipBest(hero)
            if (result.equippedCount > 0) soundSynth.play(SoundCue.LOOT_DROP)
            showToast(result.summary)
            result.updatedHero
        }
    }

    fun salvageItem(itemId: String) {
        mutateHero { hero ->
            val result = EquipmentAndCrafting.salvageSingleItem(hero, itemId)
            if (result.recycledCount > 0) soundSynth.play(SoundCue.FORGE_SUCCESS)
            showToast(result.summary)
            result.updatedHero
        }
    }

    fun salvageAllJunk() {
        mutateHero { hero ->
            val result = EquipmentAndCrafting.salvageAllJunk(hero)
            if (result.recycledCount > 0) soundSynth.play(SoundCue.FORGE_SUCCESS)
            showToast(result.summary)
            result.updatedHero
        }
    }

    fun attemptForgeUpgrade(itemId: String, equippedSlot: EquipSlot? = null) {
        mutateHero { hero ->
            val result = EquipmentAndCrafting.attemptForgeUpgrade(hero, itemId, equippedSlot)
            soundSynth.play(if (result.succeeded) SoundCue.FORGE_SUCCESS else SoundCue.FORGE_FAIL)
            showToast(result.summary)
            result.updatedHero
        }
    }

    fun gambleCategory(category: ItemCategory) {
        mutateHero { hero ->
            val cost = (250 + hero.level * 55).coerceAtLeast(250)
            if (hero.gold < cost) {
                showToast("Gambling costs $cost Gold.")
                return@mutateHero hero
            }
            if (hero.inventory.size >= GameEngine.MAX_INVENTORY_ITEMS) {
                showToast("Inventory is full.")
                return@mutateHero hero
            }
            val rolled = LootGenerator.gambleItem(hero.level, category)
            showToast("Gambled [${rolled.rarity.displayName}] ${rolled.name}!")
            hero.copy(gold = hero.gold - cost, inventory = hero.inventory + rolled)
        }
    }

    fun hireOrReviveMercenary(type: MercenaryType) {
        mutateHero { hero ->
            val cost = (type.hireCostBase + hero.level * 30)
            if (hero.gold < cost) {
                showToast("Need $cost Gold to hire/revive ${type.displayName}.")
                return@mutateHero hero
            }
            val names = mapOf(
                MercenaryType.ACT1_ROGUE to "Flavie",
                MercenaryType.ACT2_GUARD to "Emilio",
                MercenaryType.ACT3_IRON_WOLF to "Jelani",
                MercenaryType.ACT5_BARBARIAN to "Qual-Kehk's Guard"
            )
            val maxHp = 95 + hero.level * 18
            val merc = if (hero.mercenary.hired && hero.mercenary.type == type) {
                hero.mercenary.copy(alive = true, level = hero.level, currentHp = maxHp, maxHp = maxHp)
            } else {
                MercenaryState(hired = true, alive = true, name = names[type] ?: "Waheed", type = type, level = hero.level, currentHp = maxHp, maxHp = maxHp)
            }
            showToast("${merc.name} (${type.displayName}) joined your party!")
            hero.copy(gold = hero.gold - cost, mercenary = merc)
        }
    }

    fun equipMercenaryFromInventory(itemId: String) {
        mutateHero { hero ->
            if (!hero.mercenary.hired) {
                showToast("Hire a Mercenary first.")
                return@mutateHero hero
            }
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            if (!item.identified) {
                showToast("Identify item before giving it to your mercenary.")
                return@mutateHero hero
            }
            val inv = hero.inventory.toMutableList()
            val updatedMerc = when {
                item.category.isWeapon -> {
                    inv.removeAt(idx)
                    hero.mercenary.weapon?.let { inv.add(it) }
                    hero.mercenary.copy(weapon = item)
                }
                item.category == ItemCategory.ARMOR -> {
                    inv.removeAt(idx)
                    hero.mercenary.armor?.let { inv.add(it) }
                    hero.mercenary.copy(armor = item)
                }
                item.category == ItemCategory.HELM -> {
                    inv.removeAt(idx)
                    hero.mercenary.helm?.let { inv.add(it) }
                    hero.mercenary.copy(helm = item)
                }
                else -> {
                    showToast("Mercenaries can equip Weapons, Body Armor, and Helms.")
                    return@mutateHero hero
                }
            }
            showToast("Equipped ${item.name} on ${updatedMerc.name}.")
            hero.copy(inventory = inv, mercenary = updatedMerc)
        }
    }

    // ==================== STASH (PERSONAL & SHARED) ====================

    fun stashItem(itemId: String, toShared: Boolean) {
        mutateHero { hero ->
            val idx = hero.inventory.indexOfFirst { it.id == itemId }
            if (idx < 0) return@mutateHero hero
            val item = hero.inventory[idx]
            val inv = hero.inventory.toMutableList().apply { removeAt(idx) }
            if (toShared) {
                val acc = _uiState.value.account
                val updatedAcc = repository.saveAccount(acc.copy(sharedStash = acc.sharedStash + item))
                _uiState.update { it.copy(account = updatedAcc) }
                showToast("Moved ${item.displayTitle} to Shared Stash.")
                hero.copy(inventory = inv)
            } else {
                showToast("Moved ${item.displayTitle} to Personal Stash.")
                hero.copy(inventory = inv, personalStash = hero.personalStash + item)
            }
        }
    }

    fun withdrawStashedItem(itemId: String, fromShared: Boolean) {
        mutateHero { hero ->
            if (hero.inventory.size >= GameEngine.MAX_INVENTORY_ITEMS) {
                showToast("Inventory is full.")
                return@mutateHero hero
            }
            if (fromShared) {
                val acc = _uiState.value.account
                val item = acc.sharedStash.firstOrNull { it.id == itemId } ?: return@mutateHero hero
                val updatedAcc = repository.saveAccount(acc.copy(sharedStash = acc.sharedStash.filterNot { it.id == itemId }))
                _uiState.update { it.copy(account = updatedAcc) }
                hero.copy(inventory = hero.inventory + item)
            } else {
                val item = hero.personalStash.firstOrNull { it.id == itemId } ?: return@mutateHero hero
                hero.copy(personalStash = hero.personalStash.filterNot { it.id == itemId }, inventory = hero.inventory + item)
            }
        }
    }

    fun depositGoldToStash(amount: Int) {
        mutateHero { hero ->
            val transfer = amount.coerceAtMost(hero.gold).coerceAtLeast(0)
            if (transfer == 0) return@mutateHero hero
            hero.copy(gold = hero.gold - transfer, stashGold = hero.stashGold + transfer)
        }
    }

    fun withdrawGoldFromStash(amount: Int) {
        mutateHero { hero ->
            val transfer = amount.coerceAtMost(hero.stashGold).coerceAtLeast(0)
            if (transfer == 0) return@mutateHero hero
            hero.copy(gold = hero.gold + transfer, stashGold = hero.stashGold - transfer)
        }
    }

    // ==================== WAYPOINTS, DIFFICULTY & QUEST REWARDS ====================

    fun travelViaWaypoint(zoneId: String) {
        engine?.travelToZone(zoneId)
        _uiState.update { it.copy(activeModal = ActiveModal.NONE, snapshot = engine?.tick(0.0)) }
        persistActiveHero()
    }

    fun switchDifficulty(difficulty: Difficulty) {
        mutateHero { hero ->
            if (difficulty.ordinal > hero.highestUnlockedDifficulty.ordinal) {
                showToast("Defeat Baal in ${hero.highestUnlockedDifficulty.displayName} to unlock ${difficulty.displayName}!")
                return@mutateHero hero
            }
            showToast("Difficulty set to ${difficulty.displayName} (Resist Penalty: ${difficulty.resistancePenalty}%).")
            hero.copy(difficulty = difficulty, currentZoneId = "act1_town")
        }
        _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
    }

    fun claimQuestReward(questId: String) {
        val def = WorldCatalog.questById[questId] ?: return
        mutateHero { hero ->
            val prog = hero.quests[questId] ?: return@mutateHero hero
            if (prog.status != QuestStatus.COMPLETED) return@mutateHero hero
            val updatedQuests = hero.quests.toMutableMap()
            updatedQuests[questId] = prog.copy(status = QuestStatus.REWARD_CLAIMED)
            var inv = hero.inventory
            if (def.rewardWirtsLeg && inv.none { it.baseId == "wirts_leg" }) {
                inv = inv + ItemCatalog.createWirtsLeg(LootGenerator.newId())
            }
            showToast("Claimed ${def.title}: ${def.rewardSummary}")
            hero.copy(
                quests = updatedQuests,
                unspentSkillPoints = hero.unspentSkillPoints + def.rewardSkillPoints,
                unspentStatPoints = hero.unspentStatPoints + def.rewardStatPoints,
                gold = hero.gold + def.rewardGold,
                respecsRemaining = hero.respecsRemaining + (if (def.rewardRespec) 1 else 0),
                socketRewardsRemaining = hero.socketRewardsRemaining + (if (def.rewardSocket) 1 else 0),
                inventory = inv
            )
        }
    }

    // ==================== HELPERS ====================

    private fun addPotionToBeltOrInv(hero: HeroSave, potion: GameItem): HeroSave {
        val openBelt = hero.belt.indexOfFirst { it == null }
        return if (openBelt >= 0) {
            val belt = hero.belt.toMutableList().apply { this[openBelt] = potion }
            hero.copy(belt = belt)
        } else {
            hero.copy(inventory = hero.inventory + potion)
        }
    }

    private fun refreshVendorStock(hero: HeroSave) {
        val act = WorldCatalog.zoneById[hero.currentZoneId]?.act ?: 1
        _uiState.update { it.copy(vendorStock = LootGenerator.generateVendorStock(hero.level, act)) }
    }

    private fun mutateHero(transform: (HeroSave) -> HeroSave) {
        val eng = engine ?: return
        val next = transform(eng.hero)
        eng.updateHeroExternal(next)
        val snap = eng.tick(0.0)
        val updatedStore = repository.upsertHero(snap.hero)
        _uiState.update { it.copy(account = updatedStore, snapshot = snap) }
    }

    private fun persistActiveHero() {
        val eng = engine ?: return
        val updatedStore = repository.upsertHero(eng.hero)
        _uiState.update { it.copy(account = updatedStore) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }
}
